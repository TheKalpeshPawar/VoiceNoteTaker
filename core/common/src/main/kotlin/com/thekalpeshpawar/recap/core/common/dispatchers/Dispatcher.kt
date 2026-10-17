package com.thekalpeshpawar.recap.core.common.dispatchers

import javax.inject.Qualifier


@Qualifier
@Retention(AnnotationRetention.RUNTIME)
annotation class Dispatcher(
    val dispatcher: RecapDispatchers
)