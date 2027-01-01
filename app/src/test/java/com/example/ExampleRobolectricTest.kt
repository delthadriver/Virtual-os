package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.DeviceCommandResult
import com.example.data.local.DeviceCommandRouter
import com.example.ui.model.BankayAppId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertTrue("Expected non-blank app_name", appName.isNotBlank())
  }

  @Test
  fun `module launch commands route locally without a backend`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val router = DeviceCommandRouter(context)

    val result = router.route(
      rawCommand = "abre el ERP",
      installedApps = emptyList(),
      hasPendingApprovalToken = false,
      onLaunchDeviceApp = {}
    )

    assertEquals(BankayAppId.ERP, (result as DeviceCommandResult.Handled).moduleToOpen)
  }

  @Test
  fun `approval phrases require a pending operator approval token`() {
    val router = DeviceCommandRouter(ApplicationProvider.getApplicationContext())

    val withoutPendingApproval = router.route(
      rawCommand = "confirmar",
      installedApps = emptyList(),
      hasPendingApprovalToken = false,
      onLaunchDeviceApp = {}
    )
    val withPendingApproval = router.route(
      rawCommand = "confirmar",
      installedApps = emptyList(),
      hasPendingApprovalToken = true,
      onLaunchDeviceApp = {}
    )

    assertEquals(DeviceCommandResult.ForwardToBackend, withoutPendingApproval)
    assertEquals(DeviceCommandResult.ApprovePendingToken, withPendingApproval)
  }

  @Test
  fun `unrecognized operation is not reported as a local action`() {
    val router = DeviceCommandRouter(ApplicationProvider.getApplicationContext())
    val result = router.route(
      rawCommand = "revisa el inventario del servidor",
      installedApps = emptyList(),
      hasPendingApprovalToken = false,
      onLaunchDeviceApp = {}
    )

    assertFalse(result is DeviceCommandResult.Handled)
    assertEquals(DeviceCommandResult.ForwardToBackend, result)
  }
}
