// Reference market helpers: price check, listing fee, order-book fill, price change.
package proposal.gtl

enum class PriceCheck { GOOD_DEAL, FAIR, ABOVE_AVERAGE, NO_DATA }

/** Compare a listing price with the species' 7-day average (thresholds are suggestions). */
fun priceCheck(price: Long, avg7d: Long?): PriceCheck {
    if (avg7d == null || avg7d <= 0) return PriceCheck.NO_DATA
    val ratio = price.toDouble() / avg7d
    return when {
        ratio <= 0.85 -> PriceCheck.GOOD_DEAL
        ratio >= 1.20 -> PriceCheck.ABOVE_AVERAGE
        else -> PriceCheck.FAIR
    }
}

/**
 * Listing fee as the current client shows it (¥1,000 listed -> ¥975 received, i.e. 2.5%),
 * with a floor. Rate and floor are the server's to decide; these values only mirror today's screen.
 */
fun listingFee(price: Long, rate: Double = 0.025, minimum: Long = 25): Long =
    maxOf(minimum, Math.round(price * rate))

data class Offer(val unitPrice: Long, val quantity: Int)
data class Fill(val bought: Int, val total: Long, val levels: List<Offer>)

/**
 * Buy up to [wanted] units, cheapest offers first. If fewer are listed, the purchase is limited to
 * what is listed (today's rule). The server must re-run this against the live book when confirming.
 */
fun fillCheapestFirst(book: List<Offer>, wanted: Int): Fill {
    var left = wanted.coerceAtLeast(0)
    var total = 0L
    val taken = mutableListOf<Offer>()
    for (o in book.sortedBy { it.unitPrice }) {
        if (left == 0) break
        val n = minOf(left, o.quantity)
        if (n <= 0) continue
        taken += Offer(o.unitPrice, n)
        total += o.unitPrice * n
        left -= n
    }
    return Fill(wanted.coerceAtLeast(0) - left, total, taken)
}

/** Percent change between the price [periodSeconds] ago and the latest one, from history points. */
fun percentChange(history: List<Pair<Long, Long>>, nowEpoch: Long, periodSeconds: Long): Double? {
    if (history.isEmpty()) return null
    val sorted = history.sortedBy { it.first }
    val latest = sorted.last().second
    val past = sorted.lastOrNull { it.first <= nowEpoch - periodSeconds }?.second ?: return null
    if (past == 0L) return null
    return (latest - past) * 100.0 / past
}

/** Obedience cap the purchase confirmation warns about. Replace with MonMMO's real badge table. */
fun obeyLevelCap(badges: Int): Int = 10 + badges * 10
