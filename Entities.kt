package com.kukisoluciones.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "clients")
data class ClientEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fullName: String,
    val phone: String = "",
    val address: String = "",
    val registeredAt: Long = System.currentTimeMillis(),
    val photoPath: String? = null,
    val notes: String = "",
    val deletedAt: Long? = null
)

@Entity(tableName = "loans")
data class LoanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val clientId: Long,
    val principalCents: Long,
    val interestPercent: Double,
    val installmentCount: Int,
    val installmentCents: Long,
    val totalCents: Long,
    val deliveredAt: Long,
    val firstDueAt: Long,
    val status: String = "ACTIVE",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "payments")
data class PaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val loanId: Long,
    val receivedAt: Long,
    val installmentNumbers: String,
    val installmentCount: Int,
    val amountCents: Long,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "fines")
data class FineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val clientId: Long,
    val loanId: Long?,
    val amountCents: Long = 3000,
    val occurredAt: Long = System.currentTimeMillis(),
    val reason: String = "",
    val waivedAt: Long? = null,
    val waiverReason: String = ""
)

@Entity(tableName = "audit_log")
data class AuditEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val entityType: String,
    val entityId: Long,
    val action: String,
    val detail: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "cash_cuts")
data class CashCutEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fromAt: Long,
    val toAt: Long,
    val capitalCents: Long,
    val interestCents: Long,
    val finesCents: Long,
    val totalCents: Long,
    val closedAt: Long = System.currentTimeMillis()
)
