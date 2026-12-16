package com.example.raft.model

/**
 * شناسه پایدار و یکتای هر گره در کلاستر Raft.
 */
@JvmInline
value class RaftNodeId(val value: String) : Comparable<RaftNodeId> {
    init {
        require(value.isNotBlank()) { "RaftNodeId must not be blank" }
    }

    override fun compareTo(other: RaftNodeId): Int = value.compareTo(other.value)
}

/**
 * شناسه پایدار یکتایی‌ساز (idempotency) برای هر فرمان کاربردی.
 * تکرار یک فرمان با ActionId یکسان نباید هرگز اثر آن را دوبار روی ماشین وضعیت اعمال کند.
 */
@JvmInline
value class ActionId(val value: String) {
    init {
        require(value.isNotBlank()) { "ActionId must not be blank" }
    }
}
