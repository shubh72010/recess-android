package com.recess.app

import android.content.Context
import com.recess.app.data.db.RecessDatabase
import com.recess.app.data.repo.MenuRepository
import com.recess.app.data.repo.OrderRepository
import com.recess.app.data.repo.RoomAccountRepository
import com.recess.app.data.repo.RoomMenuRepository
import com.recess.app.data.repo.RoomOrderRepository
import com.recess.app.data.repo.AccountRepository
import com.recess.app.data.seed.SeedInitializer
import com.recess.app.domain.CartStore
import com.recess.app.domain.OrderService
import com.recess.app.domain.payment.MockPaymentProvider
import com.recess.app.domain.payment.PaymentProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Manual dependency graph: one place to swap Room for a real backend client. */
class AppContainer(context: Context) {

    private val database: RecessDatabase = RecessDatabase.build(context)

    val menuRepository: MenuRepository = RoomMenuRepository(database.menuDao())
    val accountRepository: AccountRepository =
        RoomAccountRepository(database.accountDao(), database.sessionDao())
    val orderRepository: OrderRepository =
        RoomOrderRepository(database.orderDao(), database.accountDao())

    /** Simulated payments only; replaceable with a gateway client. */
    val paymentProvider: PaymentProvider = MockPaymentProvider()

    val orderService = OrderService(data = orderRepository, payments = paymentProvider)
    val cartStore = CartStore()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _ready = MutableStateFlow(false)
    val ready: StateFlow<Boolean> = _ready.asStateFlow()

    init {
        scope.launch {
            try {
                SeedInitializer(database).seedIfNeeded()
            } finally {
                _ready.value = true
            }
        }
    }
}
