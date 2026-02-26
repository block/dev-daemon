package com.squareup.dev.daemon.controller

/** A controller that runs a suspending [Request] and returns a [Response] **/
interface SuspendingRequestController<Request, Response> {
    suspend fun run(request: Request): Response
}
