package com.yugentech.quill.aira.rag

import android.content.Context
import androidx.core.text.HtmlCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import org.readium.r2.shared.publication.Link
import org.readium.r2.shared.publication.Publication
import org.readium.r2.shared.util.asset.AssetRetriever
import org.readium.r2.shared.util.getOrElse
import org.readium.r2.shared.util.http.DefaultHttpClient
import org.readium.r2.streamer.PublicationOpener
import org.readium.r2.streamer.parser.DefaultPublicationParser
import timber.log.Timber
import java.io.File

data class ChapterText(
    val chapterIndex: Int,
    val chapterTitle: String,
    val text: String
)

class EpubTextExtractor(
    private val context: Context
) {

    companion object {
        private const val MIN_CHAPTER_LENGTH = 50
        private val SCRIPT_REGEX =
            Regex("<script[^>]*>[\\s\\S]*?</script>", RegexOption.IGNORE_CASE)
        private val STYLE_REGEX = Regex("<style[^>]*>[\\s\\S]*?</style>", RegexOption.IGNORE_CASE)
        private val WHITESPACE_REGEX = Regex("[ \\t]+")
        private val NEWLINE_REGEX = Regex("\\n{3,}")

        private val IGNORED_TITLES = setOf(
            "titlepage", "imprint", "colophon", "uncopyright",
            "dedication", "epigraph", "endnotes", "bibliography",
            "index", "list of illustrations", "cover", "table of contents",
            "preface", "acknowledgments", "introduction", "loi"
        )
    }

    fun extractStream(filePath: String): Flow<ChapterText> = flow {
        val file = File(filePath)
        if (!file.exists()) {
            Timber.e("EPUB file not found")
            return@flow
        }

        var openedPublication: Publication? = null
        try {
            val httpClient = DefaultHttpClient()
            val assetRetriever = AssetRetriever(context.contentResolver, httpClient)
            val parser = DefaultPublicationParser(context, httpClient, assetRetriever, null)
            val publicationOpener = PublicationOpener(parser, emptyList(), onCreatePublication = {})

            val asset = assetRetriever.retrieve(file).getOrElse { err ->
                Timber.e("Failed to retrieve EPUB asset: $err")
                return@flow
            }

            val publication = publicationOpener.open(asset, allowUserInteraction = false)
                .getOrElse { err ->
                    Timber.e("Failed to open EPUB: $err")
                    return@flow
                }

            openedPublication = publication

            val allTocLinks = flattenLinks(publication.tableOfContents)
            val hrefToTitleMap = allTocLinks.mapNotNull { link ->
                val title = link.title?.trim()
                if (title.isNullOrBlank()) {
                    null
                } else {
                    link.href.toString().substringBefore("#") to title
                }
            }.toMap()

            var validChapterCount = 0

            publication.readingOrder.forEachIndexed { index, link ->
                val cleanHref = link.href.toString().substringBefore("#")
                val rawTitle = hrefToTitleMap[cleanHref] ?: link.title?.trim() ?: ""
                val lowerTitle = rawTitle.lowercase()
                val isJunk = IGNORED_TITLES.contains(lowerTitle) || lowerTitle.startsWith("spine[")

                if (isJunk) {
                    return@forEachIndexed
                }

                validChapterCount++
                val finalTitle = rawTitle.ifBlank { "Chapter $validChapterCount" }

                try {
                    val resource = publication.get(link) ?: return@forEachIndexed

                    val bytes = resource.read().getOrElse {
                        return@forEachIndexed
                    }

                    val plainText = stripHtml(String(bytes, Charsets.UTF_8))

                    if (plainText.length >= MIN_CHAPTER_LENGTH) {
                        emit(
                            ChapterText(
                                chapterIndex = index,
                                chapterTitle = finalTitle,
                                text = plainText
                            )
                        )
                    }
                } catch (e: CancellationException) {
                    // Indexing was stopped: stop here too, not once per chapter left
                    throw e
                } catch (e: Exception) {
                    Timber.w(e, "Failed to parse an EPUB chapter")
                }
            }

        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "EPUB extraction failed")
        } finally {
            openedPublication?.close()
        }
    }.flowOn(Dispatchers.IO)

    suspend fun countChapters(filePath: String): Int = withContext(Dispatchers.IO) {
        val publication = openPublication(filePath) ?: return@withContext 0
        val count = publication.readingOrder.size
        publication.close()
        count
    }

    /**
     * The exact text of one chapter, read directly from the EPUB rather than
     * reassembled from overlapping RAG chunks — those overlap by design (so a
     * retrieved passage isn't cut awkwardly), which duplicates text at every
     * chunk boundary when naively joined for a full-chapter summary.
     */
    suspend fun extractChapter(filePath: String, chapterIndex: Int): ChapterText? =
        withContext(Dispatchers.IO) {
            val publication = openPublication(filePath) ?: return@withContext null
            try {
                val link = publication.readingOrder.getOrNull(chapterIndex)
                    ?: return@withContext null

                val hrefToTitleMap = flattenLinks(publication.tableOfContents)
                    .mapNotNull { tocLink ->
                        val title = tocLink.title?.trim()
                        if (title.isNullOrBlank()) {
                            null
                        } else {
                            tocLink.href.toString().substringBefore("#") to title
                        }
                    }.toMap()

                val cleanHref = link.href.toString().substringBefore("#")
                val title = hrefToTitleMap[cleanHref]
                    ?: link.title?.trim()?.ifBlank { null }
                    ?: "Chapter ${chapterIndex + 1}"

                val resource = publication.get(link) ?: return@withContext null
                val bytes = resource.read().getOrElse { return@withContext null }
                val plainText = stripHtml(String(bytes, Charsets.UTF_8))

                if (plainText.length < MIN_CHAPTER_LENGTH) {
                    null
                } else {
                    ChapterText(
                        chapterIndex = chapterIndex,
                        chapterTitle = title,
                        text = plainText
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.e(e, "Failed to extract an EPUB chapter")
                null
            } finally {
                publication.close()
            }
        }

    private suspend fun openPublication(filePath: String): Publication? {
        val file = File(filePath)
        if (!file.exists()) {
            Timber.e("EPUB file not found")
            return null
        }

        return try {
            val httpClient = DefaultHttpClient()
            val assetRetriever = AssetRetriever(context.contentResolver, httpClient)
            val parser = DefaultPublicationParser(context, httpClient, assetRetriever, null)
            val publicationOpener = PublicationOpener(parser, emptyList(), onCreatePublication = {})

            val asset = assetRetriever.retrieve(file).getOrElse { err ->
                Timber.e("Failed to retrieve EPUB asset: $err")
                return null
            }

            publicationOpener.open(asset, allowUserInteraction = false).getOrElse { err ->
                Timber.e("Failed to open EPUB: $err")
                return null
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.w(e, "Failed to open EPUB")
            null
        }
    }

    private fun stripHtml(html: String): String =
        HtmlCompat.fromHtml(
            html.replace(SCRIPT_REGEX, " ").replace(STYLE_REGEX, " "),
            HtmlCompat.FROM_HTML_MODE_COMPACT
        ).toString()
            .replace('\u00A0', ' ')
            .replace(WHITESPACE_REGEX, " ")
            .replace(NEWLINE_REGEX, "\n\n")
            .trim()

    private fun flattenLinks(links: List<Link>): List<Link> {
        val flatList = mutableListOf<Link>()
        for (link in links) {
            flatList.add(link)
            if (link.children.isNotEmpty()) {
                flatList.addAll(flattenLinks(link.children))
            }
        }
        return flatList
    }
}