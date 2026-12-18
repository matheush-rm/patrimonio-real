package java.util.concurrent.atomic

/** O navegador roda numa linha só, então um contador simples basta. */
class AtomicLong(private var v: Long = 0) {
    fun get(): Long = v
    fun set(n: Long) { v = n }
    fun incrementAndGet(): Long = ++v
    fun getAndIncrement(): Long = v++
    fun addAndGet(d: Long): Long { v += d; return v }
}
