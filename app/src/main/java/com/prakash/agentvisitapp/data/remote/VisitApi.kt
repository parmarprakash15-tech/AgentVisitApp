package com.prakash.agentvisitapp.data.remote

import com.prakash.agentvisitapp.data.local.VisitEntity
import java.io.IOException

/**
 * The backend contract for visits. A real implementation (e.g. Retrofit) only has to
 * honour two rules:
 *  - [uploadVisit] is idempotent on [VisitDto.id]: sending the same visit twice stores it once.
 *  - Any failure is reported by throwing; returning normally means the server has it.
 */
interface VisitApi {
    @Throws(IOException::class)
    suspend fun uploadVisit(visit: VisitDto)
}

/** Wire format, kept separate from the Room entity so either can change independently. */
data class VisitDto(
    val id: String,
    val shopName: String,
    val outcome: String,
    val note: String,
    val createdAt: Long,
)

fun VisitEntity.toDto() = VisitDto(
    id = id,
    shopName = shopName,
    outcome = outcome.name,
    note = note,
    createdAt = createdAt,
)
