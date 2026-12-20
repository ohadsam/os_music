package com.ohadsam.osmusic.core.audio

import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.tanh

/** Stereo 16-bit sound that can be read at any position (interleaved left, right). Implemented over a temporary file in :app and over arrays in tests. */
interface PcmSource {
    val frames: Long
    /** Fills [out] (2 shorts per frame) with up to [count] frames starting at [at]; returns how many frames were read (0 past the end). */
    fun read(at: Long, out: ShortArray, count: Int): Int
}

class ArrayPcmSource(private val data: ShortArray) : PcmSource {
    override val frames: Long get() = (data.size / 2).toLong()
    override fun read(at: Long, out: ShortArray, count: Int): Int {
        if (at < 0 || at >= frames) return 0
        val n = minOf(count.toLong(), frames - at).toInt()
        System.arraycopy(data, (at * 2).toInt(), out, 0, n * 2)
        return n
    }
}

/** A stretch [from, to) of source number [src] (an index into the list of sources the plan is rendered with). */
/** [rev] = played backwards (last frame of the stretch first). */
data class Piece(val src: Int, val from: Long, val to: Long, val rev: Boolean = false) { val frames: Long get() = to - from }

/** A second sound mixed over the song: source [src] starts at output frame [atFrame] (it may be negative: the sound is then entered part way) and is [gainDb] louder or quieter. */
data class Layer(val src: Int, val atFrame: Long, val gainDb: Float = 0f)

/**
 * What the person has done to a song in the editor, as plain data (the song itself is never touched): the pieces that are kept, in order (trim, cut, split and join only
 * rearrange these), fades, volume and extra sounds mixed in (another song, a recording). Every change returns a new plan, so undo is just keeping the old one. Frame
 * numbers are positions in the OUTPUT, counted in sample frames at the project's sample rate.
 */
data class EditPlan(val pieces: List<Piece>, val fadeInFrames: Long = 0, val fadeOutFrames: Long = 0, val gainDb: Float = 0f, val layers: List<Layer> = emptyList(), val fx: Fx = Fx()) {
    val frames: Long get() = pieces.sumOf { it.frames }

    /** The pieces covering output frames [start, end) (clamped to the song). */
    private fun slice(start: Long, end: Long): List<Piece> {
        val s = start.coerceIn(0, frames); val e = end.coerceIn(s, frames)
        val out = ArrayList<Piece>(); var at = 0L
        for (p in pieces) {
            val ps = at; val pe = at + p.frames; at = pe
            val a = maxOf(s, ps); val b = minOf(e, pe)
            if (b > a) out += if (p.rev) Piece(p.src, p.to - (b - ps), p.to - (a - ps), true) else Piece(p.src, p.from + (a - ps), p.from + (b - ps))
        }
        return out
    }

    private fun clampFades(f: EditPlan): EditPlan { val half = f.frames / 2; return f.copy(fadeInFrames = f.fadeInFrames.coerceIn(0, half), fadeOutFrames = f.fadeOutFrames.coerceIn(0, half)) }

    /** Keeps only [start, end): the rest of the song at both ends goes. Layers move with the sound. */
    fun trim(start: Long, end: Long): EditPlan {
        val s = start.coerceIn(0, frames); val e = end.coerceIn(s, frames)
        if (e - s <= 0) return this
        return clampFades(copy(pieces = slice(s, e), layers = layers.map { it.copy(atFrame = it.atFrame - s) }))
    }

    /** Removes [start, end) from the middle; what was after it moves up (layers after the cut move too). */
    fun cut(start: Long, end: Long): EditPlan {
        val s = start.coerceIn(0, frames); val e = end.coerceIn(s, frames)
        if (e <= s || e - s >= frames) return this
        val len = e - s
        return clampFades(copy(pieces = slice(0, s) + slice(e, frames), layers = layers.map { if (it.atFrame >= e) it.copy(atFrame = it.atFrame - len) else if (it.atFrame > s) it.copy(atFrame = s) else it }))
    }

    /** Two songs: before and after [at] (nothing happens when [at] is at either end). Fades stay on the outer ends; layers stay with the part they start in. */
    fun split(at: Long): Pair<EditPlan, EditPlan>? {
        if (at <= 0 || at >= frames) return null
        val first = copy(pieces = slice(0, at), fadeOutFrames = 0, layers = layers.filter { it.atFrame < at })
        val second = copy(pieces = slice(at, frames), fadeInFrames = 0, layers = layers.filter { it.atFrame >= at }.map { it.copy(atFrame = it.atFrame - at) })
        return clampFades(first) to clampFades(second)
    }

    /** Puts all of source [src] ([sourceFrames] long) after the song ("paste at the end"). */
    fun append(src: Int, sourceFrames: Long): EditPlan = if (sourceFrames <= 0) this else clampFades(copy(pieces = pieces + Piece(src, 0, sourceFrames)))

    /** Puts source [src] into the song at output frame [at] (paste in the middle): the song is split there and the new sound goes between the halves. */
    fun insert(at: Long, src: Int, sourceFrames: Long): EditPlan {
        if (sourceFrames <= 0) return this
        val a = at.coerceIn(0, frames)
        return clampFades(copy(pieces = slice(0, a) + Piece(src, 0, sourceFrames) + slice(a, frames), layers = layers.map { if (it.atFrame >= a) it.copy(atFrame = it.atFrame + sourceFrames) else it }))
    }

    /** Plays [start, end) backwards (every piece in it flips and their order reverses). Doing it twice gives the original back. */
    fun reverse(start: Long, end: Long): EditPlan {
        val s = start.coerceIn(0, frames); val e = end.coerceIn(s, frames)
        if (e - s < 2) return this
        val middle = slice(s, e).reversed().map { it.copy(rev = !it.rev) }
        return copy(pieces = slice(0, s) + middle + slice(e, frames))
    }

    fun withFades(inFrames: Long, outFrames: Long): EditPlan = clampFades(copy(fadeInFrames = inFrames.coerceAtLeast(0), fadeOutFrames = outFrames.coerceAtLeast(0)))
    fun withFx(fx: Fx): EditPlan = copy(fx = fx.clamped())
    fun withGain(db: Float): EditPlan = copy(gainDb = db.coerceIn(-24f, 24f))
    fun addLayer(layer: Layer): EditPlan = copy(layers = layers + layer)
    fun withLayer(index: Int, layer: Layer): EditPlan = if (index !in layers.indices) this else copy(layers = layers.mapIndexed { i, l -> if (i == index) layer else l })
    fun removeLayer(index: Int): EditPlan = copy(layers = layers.filterIndexed { i, _ -> i != index })

    companion object {
        fun of(src: Int, frames: Long) = EditPlan(listOf(Piece(src, 0, frames)))
    }
}

/** Undo and redo for immutable states (an [EditPlan] or a [MultiTrack]): a new change forgets what could have been redone. */
class History<T>(initial: T, private val limit: Int = 50) {
    private val past = ArrayList<T>(); private val future = ArrayList<T>()
    var current: T = initial; private set
    val canUndo: Boolean get() = past.isNotEmpty()
    val canRedo: Boolean get() = future.isNotEmpty()
    fun push(state: T) { if (state == current) return; past += current; if (past.size > limit) past.removeAt(0); current = state; future.clear() }
    fun undo() { if (past.isEmpty()) return; future += current; current = past.removeAt(past.lastIndex) }
    fun redo() { if (future.isEmpty()) return; past += current; current = future.removeAt(future.lastIndex) }
}
typealias EditHistory = History<EditPlan>

/** Plays a plan into blocks of 16-bit stereo: used for the preview (from any position) and for the export. Pure; sources are read on demand, so a whole song never sits in memory. */
object EditRenderer {
    const val BLOCK = 4096
    /** The sample rate every plan is rendered at (what the editor decodes to). */
    const val PcmRate = 44100
    private fun lin(db: Float) = 10.0.pow(db / 20.0).toFloat()

    /** A gentle limiter: below 0.9 untouched, above it rounded off toward 1 instead of clipping hard. */
    internal fun limit(x: Float): Float { val a = abs(x); return if (a <= 0.9f) x else (0.9f + 0.1f * tanh((a - 0.9f) / 0.1f)).let { if (x < 0) -it else it } }

    /** Renders output frames [from, plan.frames) in blocks; [sink] gets (interleaved shorts, frames in the block) and its array is reused. Stops early when [stop] says so. */
    fun render(plan: EditPlan, sources: List<PcmSource>, from: Long = 0, stop: () -> Boolean = { false }, sink: (ShortArray, Int) -> Unit) {
        val total = plan.frames
        val mix = FloatArray(BLOCK * 2); val tmp = ShortArray(BLOCK * 2); val out = ShortArray(BLOCK * 2)
        val master = lin(plan.gainDb)
        val fxp = if (plan.fx.isOff) null else FxProcessor(PcmRate, plan.fx)
        var pos = from.coerceIn(0, total)
        while (pos < total) {
            if (stop()) return
            val n = minOf(BLOCK.toLong(), total - pos).toInt()
            java.util.Arrays.fill(mix, 0, n * 2, 0f)
            var at = 0L
            for (p in plan.pieces) {
                val ps = at; val pe = at + p.frames; at = pe
                val a = maxOf(pos, ps); val b = minOf(pos + n, pe)
                if (b <= a) continue
                val src = sources.getOrNull(p.src) ?: continue
                val o = (a - pos).toInt()
                if (p.rev) {
                    val got = src.read(p.to - (b - ps), tmp, (b - a).toInt())
                    for (j in 0 until got) { val k = (got - 1 - j) * 2; mix[(o + j) * 2] += tmp[k] / 32768f; mix[(o + j) * 2 + 1] += tmp[k + 1] / 32768f }
                } else {
                    val got = src.read(p.from + (a - ps), tmp, (b - a).toInt())
                    for (i in 0 until got * 2) mix[o * 2 + i] += tmp[i] / 32768f
                }
            }
            for (layer in plan.layers) {
                val src = sources.getOrNull(layer.src) ?: continue
                val ls = layer.atFrame; val le = layer.atFrame + src.frames
                val a = maxOf(pos, ls); val b = minOf(pos + n, le)
                if (b <= a) continue
                val g = lin(layer.gainDb)
                val got = src.read(a - ls, tmp, (b - a).toInt())
                val o = (a - pos).toInt()
                for (i in 0 until got * 2) mix[o * 2 + i] += tmp[i] / 32768f * g
            }
            fxp?.process(mix, n)
            for (i in 0 until n) {
                val f = pos + i
                var g = master
                if (plan.fadeInFrames > 0 && f < plan.fadeInFrames) g *= f.toFloat() / plan.fadeInFrames
                val left = total - f
                if (plan.fadeOutFrames > 0 && left <= plan.fadeOutFrames) g *= (left - 1).coerceAtLeast(0).toFloat() / plan.fadeOutFrames
                out[i * 2] = (limit(mix[i * 2] * g) * 32768f).toInt().coerceIn(-32768, 32767).toShort()
                out[i * 2 + 1] = (limit(mix[i * 2 + 1] * g) * 32768f).toInt().coerceIn(-32768, 32767).toShort()
            }
            sink(out, n)
            pos += n
        }
    }

    /** The loudest sample of the rendered plan, 0..1 (used for "make it as loud as is safe"). */
    fun peak(plan: EditPlan, sources: List<PcmSource>): Float {
        var m = 0
        render(plan.copy(gainDb = 0f), sources) { b, n -> for (i in 0 until n * 2) m = maxOf(m, abs(b[i].toInt())) }
        return m / 32768f
    }

    /** The gain (dB) that brings the plan's peak to -1 dBFS, within the plan's gain range (0 when silent). */
    fun normalizeGainDb(plan: EditPlan, sources: List<PcmSource>): Float {
        val p = peak(plan, sources); if (p < 1e-4f) return 0f
        return (20 * kotlin.math.log10(0.891f / p)).coerceIn(-24f, 24f)
    }
}
