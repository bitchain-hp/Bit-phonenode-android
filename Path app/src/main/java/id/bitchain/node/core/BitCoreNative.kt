package id.bitchain.node.core

import java.security.MessageDigest

object BitCoreNative {
    const val CHAIN_ID = "BIT-PHONENODE-V1"
    const val PREFIX = "bit"
    const val MAX_SUPPLY_UNITS = 2_100_000L * 100_000_000L
    const val INITIAL_REWARD_UNITS = 10L * 100_000_000L
    const val HALVING_INTERVAL = 7000L
    const val BASE_DIFFICULTY = 18

    fun dsha256Hex(input: ByteArray): String {
        val md = MessageDigest.getInstance("SHA-256")
        val first = md.digest(input)
        val second = md.digest(first)
        return second.joinToString("") { "%02x".format(it) }
    }

    fun normalizeBitAddress(addr: String): String {
        val clean = addr.trim().lowercase()
        return when {
            clean.startsWith("bit:") -> "bit" + clean.removePrefix("bit:")
            clean.startsWith("bs:") -> "bit" + clean.removePrefix("bs:")
            else -> clean
        }
    }

    fun blockRewardUnits(height: Long, mintedUnits: Long): Long {
        if (height <= 0L || mintedUnits >= MAX_SUPPLY_UNITS) return 0L
        val halvings = (height / HALVING_INTERVAL).coerceAtMost(62L)
        val reward = INITIAL_REWARD_UNITS shr halvings.toInt()
        val remaining = MAX_SUPPLY_UNITS - mintedUnits
        return minOf(reward, remaining)
    }
}
