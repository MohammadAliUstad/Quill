package com.yugentech.quill.reader.ui.components.engine.pageturn

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.webkit.WebView
import com.yugentech.quill.reader.ui.components.paper.PaperShader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.json.JSONTokener
import kotlin.coroutines.resume

/**
 * What a chapter showed of a page further on.
 *
 * @param pagesLeft how many pages the chapter has after the one it's on
 * @param picture null if the page isn't in this chapter, or can't be drawn
 */
internal class PagePeek(val pagesLeft: Int, val picture: Bitmap?)

/**
 * Draws a page that isn't on the screen, without going there: the chapter is laid out as one long
 * row of pages, so where every word of it is can be asked for. The picture has the words and
 * pictures only, in one ink, which is enough for something that's just faintly seen.
 *
 * @param ahead how many pages on, from the page the chapter is on or, with [fromStart], its first
 * @param shrink how much smaller than the screen the picture is
 * @return null if the chapter isn't ready yet
 */
internal suspend fun WebView.peek(ahead: Int, fromStart: Boolean, rightToLeft: Boolean, shrink: Int): PagePeek? {
    val answer = suspendCancellableCoroutine { continuation ->
        evaluateJavascript("($DRAW_PAGE)($ahead, $fromStart, $rightToLeft, $shrink)") {
            if (continuation.isActive) continuation.resume(it)
        }
    }
    return withContext(Dispatchers.Default) {
        // The script's answer is JSON inside a JSON string
        val json = (JSONTokener(answer ?: "null").nextValue() as? String)?.let(::JSONObject)
            ?: return@withContext null
        val picture = json.optString("picture").substringAfter("base64,", "").takeIf { it.isNotEmpty() }?.let {
            val bytes = Base64.decode(it, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }
        PagePeek(json.getInt("left"), picture)
    }
}

private fun css(color: Int) = "#%06x".format(color and 0xFFFFFF)

private val DRAW_PAGE = """
function(ahead, fromStart, rtl, shrink) {
    var W = window.innerWidth, H = window.innerHeight, root = document.scrollingElement;
    if (!W || !H || !root || !document.body || document.readyState !== 'complete') return null;
    if (document.fonts && document.fonts.status !== 'loaded') return null;
    var scrolled = Math.abs(window.scrollX);
    var left = Math.round((root.scrollWidth - scrolled) / W) - 1;
    var skip = fromStart ? ahead - Math.round(scrolled / W) : ahead;
    var isSideways = getComputedStyle(document.body).writingMode.indexOf('horizontal') !== 0;
    if (skip > left || isSideways) return JSON.stringify({ left: left });

    var x0 = skip * W * (rtl ? -1 : 1);
    var scale = (window.devicePixelRatio || 1) / shrink;

    function draw(withPictures) {
        var canvas = document.createElement('canvas');
        canvas.width = Math.round(W * scale);
        canvas.height = Math.round(H * scale);
        var pen = canvas.getContext('2d', { alpha: false });
        pen.fillStyle = '${css(PaperShader.PAPER)}';
        pen.fillRect(0, 0, canvas.width, canvas.height);
        pen.scale(scale, scale);
        pen.fillStyle = '${css(PaperShader.INK)}';
        pen.textAlign = 'left';
        var range = document.createRange();

        function isOn(r) {
            return r.width > 0 && r.right > x0 && r.left < x0 + W && r.bottom > 0 && r.top < H;
        }

        function write(node) {
            var text = node.data;
            if (!/\S/.test(text)) return;
            range.selectNodeContents(node);
            if (!isOn(range.getBoundingClientRect())) return;
            var style = getComputedStyle(node.parentElement);
            if (style.visibility === 'hidden') return;
            pen.font = style.fontStyle + (style.fontVariantCaps === 'small-caps' ? ' small-caps ' : ' ') +
                style.fontWeight + ' ' + style.fontSize + ' ' + style.fontFamily;
            if ('letterSpacing' in pen) pen.letterSpacing = style.letterSpacing === 'normal' ? '0px' : style.letterSpacing;
            var rise = pen.measureText('x').fontBoundingBoxAscent || parseFloat(style.fontSize) * 0.8;

            function put(from, to) {
                range.setStart(node, from);
                range.setEnd(node, to);
                var places = range.getClientRects();
                // A word broken over two lines
                if (places.length > 1 && to - from > 1) {
                    for (var i = from; i < to; i++) put(i, i + 1);
                    return;
                }
                if (!places.length || !isOn(places[0])) return;
                var word = text.slice(from, to);
                if (style.textTransform === 'uppercase') word = word.toUpperCase();
                else if (style.textTransform === 'lowercase') word = word.toLowerCase();
                pen.fillText(word, places[0].left - x0, places[0].top + rise);
            }

            var words = /\S+/g, found;
            while ((found = words.exec(text))) put(found.index, found.index + found[0].length);
        }

        (function visit(parent) {
            for (var node = parent.firstChild; node; node = node.nextSibling) {
                if (node.nodeType === 3) write(node);
                if (node.nodeType !== 1 || /^(script|style|rt|rp)$/i.test(node.nodeName)) continue;
                var r = node.getBoundingClientRect();
                if (r.width && r.height && !isOn(r)) continue;
                if (/^img$/i.test(node.nodeName)) {
                    if (withPictures && isOn(r)) {
                        try { pen.drawImage(node, r.left - x0, r.top, r.width, r.height); } catch (e) {}
                    }
                } else visit(node);
            }
        })(document.body);
        return canvas.toDataURL('image/jpeg', 0.8);
    }

    var picture;
    // A picture from somewhere else locks the canvas
    try { picture = draw(true); } catch (e) { picture = draw(false); }
    return JSON.stringify({ left: left, picture: picture });
}
"""
