package com.example.raft.transport

import com.example.raft.model.RaftMessage
import com.example.raft.model.RaftNodeId

/**
 * قرارداد انتزاعی لایه ارسال پیام Raft.
 * در فاز ۳ صرفاً توسط شبیه‌ساز قطعی خطا (InMemoryFaultyTransport) پیاده‌سازی می‌شود؛
 * هیچ لایه شبکه واقعی در این فاز وجود ندارد.
 */
interface RaftTransport {
    fun send(from: RaftNodeId, to: RaftNodeId, message: RaftMessage)
}
