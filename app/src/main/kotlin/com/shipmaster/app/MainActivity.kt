package com.shipmaster.app

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.shipmaster.app.ui.ShipMasterRoot

class MainActivity : ComponentActivity() {

  private var openTabSignal by mutableStateOf<Pair<Int, String>?>(null)
  private var selectCategorySignal by mutableStateOf<Pair<Int, Long>?>(null)
  private var openFinishSignal by mutableStateOf<Pair<Int, Long?>?>(null)
  private var openReportSignal by mutableStateOf<Triple<Int, String?, String?>?>(null)
  private var signalSeq by mutableIntStateOf(0)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      window.isNavigationBarContrastEnforced = false
    }
    consumeIntent(intent)

    setContent {
      ShipMasterRoot(
        openTabSignal = openTabSignal,
        selectCategorySignal = selectCategorySignal,
        openFinishSignal = openFinishSignal,
        openReportSignal = openReportSignal,
      )
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    consumeIntent(intent)
  }

  private fun consumeIntent(intent: Intent?) {
    intent ?: return
    val openTab = intent.getStringExtra(EXTRA_OPEN_TAB)
    val openFinish = intent.getBooleanExtra(EXTRA_OPEN_FINISH, false)
    val finishCatId = intent.getLongExtra(EXTRA_FINISH_CATEGORY_ID, -1L).takeIf { it > 0L }
    val selectCatId = intent.getLongExtra(EXTRA_SELECT_CATEGORY_ID, -1L).takeIf { it > 0L }
    val reportTab = intent.getStringExtra(EXTRA_REPORT_TAB)
    val reportPeriod = intent.getStringExtra(EXTRA_REPORT_PERIOD)

    when {
      openFinish -> {
        signalSeq++
        openFinishSignal = signalSeq to finishCatId
      }
      selectCatId != null -> {
        signalSeq++
        selectCategorySignal = signalSeq to selectCatId
      }
      reportTab != null || reportPeriod != null -> {
        signalSeq++
        openReportSignal = Triple(signalSeq, reportTab, reportPeriod)
      }
      openTab != null -> {
        signalSeq++
        openTabSignal = signalSeq to openTab
      }
    }
  }

  companion object {
    const val EXTRA_OPEN_TAB = "extra_open_tab"
    const val EXTRA_OPEN_FINISH = "extra_open_finish"
    const val EXTRA_FINISH_CATEGORY_ID = "extra_finish_category_id"
    const val EXTRA_SELECT_CATEGORY_ID = "extra_select_category_id"
    const val EXTRA_REPORT_TAB = "extra_report_tab"
    const val EXTRA_REPORT_PERIOD = "extra_report_period"
  }
}
