package com.bruhmomentumtr.wearfiles

/**
 * Dedicated SAF / DocumentsUI picker entry point mirroring AOSP DocumentsUI's PickActivity.
 *
 * Kept separate from the launcher activity so it runs cleanly inside the calling app's task
 * (without `taskAffinity=""`) when invoked via `startActivityForResult` from apps like LocalSend.
 */
class PickActivity : MainActivity()
