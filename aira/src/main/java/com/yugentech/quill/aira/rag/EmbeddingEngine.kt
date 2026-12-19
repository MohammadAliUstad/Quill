package com.yugentech.quill.aira.rag

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtException
import ai.onnxruntime.OrtSession
import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.io.IOException
import java.nio.LongBuffer
import kotlin.math.sqrt

class EmbeddingEngine(
    private val context: Context
) {
    @Volatile
    private var ortEnv: OrtEnvironment? = null

    @Volatile
    private var ortSession: OrtSession? = null

    @Volatile
    private var tokenizer: WordPieceTokenizer? = null

    private val initMutex = Mutex()
    private var hasRecopiedModel = false

    /** Opens the model if it isn't open yet. False if it can't be opened: nothing can be embedded. */
    suspend fun init(): Boolean = withContext(Dispatchers.IO) {
        if (ortSession != null) return@withContext true

        initMutex.withLock {
            if (ortSession != null) return@withContext true

            try {
                ortEnv = OrtEnvironment.getEnvironment()

                val options = OrtSession.SessionOptions().apply {
                    setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
                    setIntraOpNumThreads(1)
                }

                val session = openModel(ortEnv!!, options)
                tokenizer = WordPieceTokenizer(context)
                ortSession = session
                true
            } catch (e: Exception) {
                Timber.e(e, "Failed to initialize EmbeddingEngine")
                false
            }
        }
    }

    /**
     * Opens the model from its copy in the cache. A copy that can't be opened (older versions could
     * leave a half-written one) is made again, once per app run so a model that never opens isn't
     * copied over and over.
     */
    private fun openModel(env: OrtEnvironment, options: OrtSession.SessionOptions): OrtSession {
        val modelFile = File(context.cacheDir, MODEL_FILE)
        if (!modelFile.exists()) copyModel(modelFile)

        return try {
            env.createSession(modelFile.absolutePath, options)
        } catch (e: OrtException) {
            if (hasRecopiedModel) throw e
            hasRecopiedModel = true
            Timber.w("The cached model can't be opened; copying it again")
            copyModel(modelFile)
            env.createSession(modelFile.absolutePath, options)
        }
    }

    // Written under another name and renamed once complete, so being cut off midway never leaves
    // half a model behind
    private fun copyModel(modelFile: File) {
        val partFile = File(modelFile.path + ".part")
        context.assets.open(MODEL_FILE).use { input ->
            partFile.outputStream().use { output -> input.copyTo(output) }
        }
        modelFile.delete()
        if (!partFile.renameTo(modelFile)) throw IOException("Couldn't save the model")
    }

    suspend fun embed(text: String): FloatArray? = withContext(Dispatchers.Default) {
        if (text.isBlank()) return@withContext null

        if (!init()) return@withContext null

        val env = ortEnv ?: return@withContext null
        val session = ortSession ?: return@withContext null
        val tok = tokenizer ?: return@withContext null

        try {
            val tokenIds = tok.tokenize(text)
            val seqLen = tokenIds.size.toLong()
            val shape = longArrayOf(1L, seqLen)

            val inputIdsTensor = OnnxTensor.createTensor(env, LongBuffer.wrap(tokenIds), shape)
            val maskTensor = OnnxTensor.createTensor(
                env,
                LongBuffer.wrap(LongArray(tokenIds.size) { 1L }),
                shape
            )
            val typeIdsTensor =
                OnnxTensor.createTensor(env, LongBuffer.wrap(LongArray(tokenIds.size)), shape)

            val inputs = mapOf(
                "input_ids" to inputIdsTensor,
                "attention_mask" to maskTensor,
                "token_type_ids" to typeIdsTensor
            )

            val results = session.run(inputs)

            @Suppress("UNCHECKED_CAST")
            val hiddenState = results[0].value as Array<Array<FloatArray>>
            val pooled = hiddenState[0][0]

            inputIdsTensor.close()
            maskTensor.close()
            typeIdsTensor.close()
            results.close()

            return@withContext normalize(pooled)

        } catch (e: Exception) {
            Timber.e(e, "Embedding inference failed")
            return@withContext null
        }
    }

    fun close() {
        ortSession?.close()
        ortEnv?.close()
        ortSession = null
        ortEnv = null
    }

    private fun normalize(v: FloatArray): FloatArray {
        var sumSq = 0f
        for (x in v) sumSq += x * x
        val norm = sqrt(sumSq)
        if (norm == 0f) return v
        return FloatArray(v.size) { i -> v[i] / norm }
    }

    companion object {
        private const val MODEL_FILE = "model.onnx"
        const val BGE_QUERY_PREFIX = "Represent this sentence for searching relevant passages: "

        fun cosineSimilarity(a: FloatArray, b: FloatArray): Float {
            if (a.size != b.size) return 0f
            var dot = 0f
            for (i in a.indices) dot += a[i] * b[i]
            return dot
        }
    }
}