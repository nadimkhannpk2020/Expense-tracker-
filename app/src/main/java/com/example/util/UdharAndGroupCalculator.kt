package com.example.util

import com.example.data.local.ExpenseGroupEntity
import com.example.data.local.GroupExpenseEntity
import com.example.data.local.GroupExpenseSplitEntity
import com.example.data.local.GroupMemberEntity
import com.example.data.local.UdharContactEntity
import com.example.data.local.UdharTransactionEntity
import com.example.data.model.UdharTransactionType
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToLong

enum class UdharBalanceStatus(val label: String) {
    YOU_GET("You Get"),
    YOU_PAY("You Pay"),
    SETTLED("Settled")
}

data class UdharContactSummary(
    val contact: UdharContactEntity,
    val totalLent: Double,
    val totalBorrowed: Double,
    val totalReceived: Double,
    val totalPaid: Double,
    /** Positive = You will receive from contact; Negative = You need to pay contact; 0 = Settled */
    val netBalance: Double,
    val status: UdharBalanceStatus,
    val transactions: List<UdharTransactionEntity>
) {
    val outstandingReceivable: Double get() = if (netBalance > 0.005) netBalance else 0.0
    val outstandingPayable: Double get() = if (netBalance < -0.005) abs(netBalance) else 0.0
}

data class UdharOverallSummary(
    val totalToReceive: Double = 0.0,
    val totalToPay: Double = 0.0,
    val totalReceived: Double = 0.0,
    val totalPaid: Double = 0.0,
    val totalOutstandingReceivable: Double = 0.0,
    val totalOutstandingPayable: Double = 0.0,
    val contactsYouGetCount: Int = 0,
    val contactsYouPayCount: Int = 0,
    val settledContactsCount: Int = 0
)

data class GroupMemberBalance(
    val member: GroupMemberEntity,
    val totalPaid: Double,
    val totalShare: Double,
    /** Positive = Gets back; Negative = Owes; 0 = Settled */
    val netBalance: Double
) {
    val amountToReceive: Double get() = if (netBalance > 0.005) netBalance else 0.0
    val amountToPay: Double get() = if (netBalance < -0.005) abs(netBalance) else 0.0
    val isSettled: Boolean get() = abs(netBalance) <= 0.005
}

data class GroupSettlementSuggestion(
    val fromMember: GroupMemberEntity,
    val toMember: GroupMemberEntity,
    val amount: Double
)

data class GroupExpenseWithSplits(
    val expense: GroupExpenseEntity,
    val paidByName: String,
    val splits: List<GroupExpenseSplitEntity>
)

data class GroupSummary(
    val group: ExpenseGroupEntity,
    val members: List<GroupMemberEntity>,
    val expenses: List<GroupExpenseWithSplits>,
    val totalGroupExpense: Double,
    val memberBalances: List<GroupMemberBalance>,
    val settlements: List<GroupSettlementSuggestion>,
    val isFullySettled: Boolean
)

object UdharAndGroupCalculator {

    private const val EPSILON = 0.005

    fun round2(value: Double): Double = (value * 100.0).roundToLong() / 100.0

    fun computeContactSummaries(
        contacts: List<UdharContactEntity>,
        transactions: List<UdharTransactionEntity>
    ): List<UdharContactSummary> {
        val grouped = transactions.groupBy { it.contactId }
        return contacts.map { contact ->
            val txs = grouped[contact.id].orEmpty()
                .sortedWith(compareByDescending<UdharTransactionEntity> { it.dateMillis }.thenByDescending { it.id })
            var totalLent = 0.0
            var totalBorrowed = 0.0
            var totalReceived = 0.0
            var totalPaid = 0.0

            txs.forEach { tx ->
                when (tx.type) {
                    UdharTransactionType.LENT.name -> totalLent += tx.amount
                    UdharTransactionType.BORROWED.name -> totalBorrowed += tx.amount
                    UdharTransactionType.PAYMENT_RECEIVED.name -> totalReceived += tx.amount
                    UdharTransactionType.PAYMENT_GIVEN.name -> totalPaid += tx.amount
                }
            }

            // Net balance: positive => person owes you; negative => you owe person
            val net = round2((totalLent - totalReceived) - (totalBorrowed - totalPaid))
            val status = when {
                net > EPSILON -> UdharBalanceStatus.YOU_GET
                net < -EPSILON -> UdharBalanceStatus.YOU_PAY
                else -> UdharBalanceStatus.SETTLED
            }

            UdharContactSummary(
                contact = contact,
                totalLent = round2(totalLent),
                totalBorrowed = round2(totalBorrowed),
                totalReceived = round2(totalReceived),
                totalPaid = round2(totalPaid),
                netBalance = if (status == UdharBalanceStatus.SETTLED) 0.0 else net,
                status = status,
                transactions = txs
            )
        }.sortedWith(
            compareByDescending<UdharContactSummary> { it.status != UdharBalanceStatus.SETTLED }
                .thenByDescending { abs(it.netBalance) }
                .thenBy { it.contact.name.lowercase() }
        )
    }

    fun computeOverallUdharSummary(contactSummaries: List<UdharContactSummary>): UdharOverallSummary {
        var totalLent = 0.0
        var totalBorrowed = 0.0
        var totalReceived = 0.0
        var totalPaid = 0.0
        var outstandingGet = 0.0
        var outstandingPay = 0.0
        var getCount = 0
        var payCount = 0
        var settledCount = 0

        contactSummaries.forEach { s ->
            totalLent += s.totalLent
            totalBorrowed += s.totalBorrowed
            totalReceived += s.totalReceived
            totalPaid += s.totalPaid
            when (s.status) {
                UdharBalanceStatus.YOU_GET -> {
                    outstandingGet += s.outstandingReceivable
                    getCount++
                }
                UdharBalanceStatus.YOU_PAY -> {
                    outstandingPay += s.outstandingPayable
                    payCount++
                }
                UdharBalanceStatus.SETTLED -> settledCount++
            }
        }

        return UdharOverallSummary(
            totalToReceive = round2(totalLent),
            totalToPay = round2(totalBorrowed),
            totalReceived = round2(totalReceived),
            totalPaid = round2(totalPaid),
            totalOutstandingReceivable = round2(outstandingGet),
            totalOutstandingPayable = round2(outstandingPay),
            contactsYouGetCount = getCount,
            contactsYouPayCount = payCount,
            settledContactsCount = settledCount
        )
    }

    /**
     * Splits [totalAmount] equally across [memberIds] with penny-accurate remainder distribution
     * so the sum of individual shares always equals [totalAmount].
     */
    fun computeEqualSplits(totalAmount: Double, memberIds: List<Long>): List<Pair<Long, Double>> {
        if (memberIds.isEmpty() || totalAmount <= 0.0) return emptyList()
        val totalPaise = (totalAmount * 100.0).roundToLong()
        val base = totalPaise / memberIds.size
        val remainder = (totalPaise % memberIds.size).toInt()
        return memberIds.mapIndexed { index, memberId ->
            val paise = base + if (index < remainder) 1 else 0
            memberId to (paise / 100.0)
        }
    }

    /**
     * Computes shares from member percentages. Percentages must sum to 100 (±0.1).
     */
    fun computePercentageSplits(
        totalAmount: Double,
        memberPercentages: List<Pair<Long, Double>>
    ): List<Triple<Long, Double, Double>> {
        if (memberPercentages.isEmpty() || totalAmount <= 0.0) return emptyList()
        val totalPaise = (totalAmount * 100.0).roundToLong()
        val rawShares = memberPercentages.map { (id, pct) ->
            Triple(id, pct, ((totalAmount * pct / 100.0) * 100.0).roundToLong())
        }.toMutableList()
        val diff = totalPaise - rawShares.sumOf { it.third }
        if (diff != 0L && rawShares.isNotEmpty()) {
            val lastIdx = rawShares.lastIndex
            val last = rawShares[lastIdx]
            rawShares[lastIdx] = last.copy(third = (last.third + diff).coerceAtLeast(0L))
        }
        return rawShares.map { (id, pct, paise) -> Triple(id, paise / 100.0, round2(pct)) }
    }

    fun computeGroupSummaries(
        groups: List<ExpenseGroupEntity>,
        allMembers: List<GroupMemberEntity>,
        allExpenses: List<GroupExpenseEntity>,
        allSplits: List<GroupExpenseSplitEntity>
    ): List<GroupSummary> {
        val membersByGroup = allMembers.groupBy { it.groupId }
        val expensesByGroup = allExpenses.groupBy { it.groupId }
        val splitsByExpense = allSplits.groupBy { it.expenseId }

        return groups.map { group ->
            val members = membersByGroup[group.id].orEmpty()
            val memberMap = members.associateBy { it.id }
            val expenses = expensesByGroup[group.id].orEmpty()
                .sortedWith(compareByDescending<GroupExpenseEntity> { it.dateMillis }.thenByDescending { it.id })

            val paidByMember = mutableMapOf<Long, Double>()
            val shareByMember = mutableMapOf<Long, Double>()
            members.forEach {
                paidByMember[it.id] = 0.0
                shareByMember[it.id] = 0.0
            }

            var totalRealExpense = 0.0
            val expensesWithSplits = expenses.map { exp ->
                val splits = splitsByExpense[exp.id].orEmpty()
                if (!exp.isSettlement) {
                    totalRealExpense += exp.amount
                }
                paidByMember[exp.paidByMemberId] = (paidByMember[exp.paidByMemberId] ?: 0.0) + exp.amount
                splits.forEach { sp ->
                    shareByMember[sp.memberId] = (shareByMember[sp.memberId] ?: 0.0) + sp.shareAmount
                }
                GroupExpenseWithSplits(
                    expense = exp,
                    paidByName = memberMap[exp.paidByMemberId]?.name ?: "Member",
                    splits = splits
                )
            }

            val balances = members.map { m ->
                val paid = round2(paidByMember[m.id] ?: 0.0)
                val share = round2(shareByMember[m.id] ?: 0.0)
                val net = round2(paid - share)
                GroupMemberBalance(
                    member = m,
                    totalPaid = paid,
                    totalShare = share,
                    netBalance = if (abs(net) <= EPSILON) 0.0 else net
                )
            }

            val settlements = computeSimplifiedSettlements(balances)
            GroupSummary(
                group = group,
                members = members,
                expenses = expensesWithSplits,
                totalGroupExpense = round2(totalRealExpense),
                memberBalances = balances,
                settlements = settlements,
                isFullySettled = settlements.isEmpty()
            )
        }
    }

    private fun computeSimplifiedSettlements(
        balances: List<GroupMemberBalance>
    ): List<GroupSettlementSuggestion> {
        val debtors = balances
            .filter { it.netBalance < -EPSILON }
            .map { it.member to abs(it.netBalance) }
            .sortedByDescending { it.second }
            .toMutableList()
        val creditors = balances
            .filter { it.netBalance > EPSILON }
            .map { it.member to it.netBalance }
            .sortedByDescending { it.second }
            .toMutableList()

        val result = mutableListOf<GroupSettlementSuggestion>()
        var dIdx = 0
        var cIdx = 0
        while (dIdx < debtors.size && cIdx < creditors.size) {
            val (debtor, debtAmt) = debtors[dIdx]
            val (creditor, credAmt) = creditors[cIdx]
            val settleAmt = round2(min(debtAmt, credAmt))
            if (settleAmt > EPSILON) {
                result += GroupSettlementSuggestion(
                    fromMember = debtor,
                    toMember = creditor,
                    amount = settleAmt
                )
            }
            val remDebt = round2(debtAmt - settleAmt)
            val remCred = round2(credAmt - settleAmt)
            debtors[dIdx] = debtor to remDebt
            creditors[cIdx] = creditor to remCred
            if (remDebt <= EPSILON) dIdx++
            if (remCred <= EPSILON) cIdx++
        }
        return result
    }
}
