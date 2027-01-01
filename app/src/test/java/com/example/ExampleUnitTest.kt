package com.example

import com.example.data.api.BankayErpRegistry
import org.junit.Assert.*
import org.junit.Test

/**
 * Example local unit test, which will execute on the development machine (host).
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun `ERP registry exposes all canonical modules`() {
    assertEquals(21, BankayErpRegistry.modules.size)
    assertEquals("dashboard", BankayErpRegistry.modules.first().key)
    assertEquals("erp.dashboard.read", BankayErpRegistry.modules.first().readCap)
    assertEquals("erp.dashboard.write", BankayErpRegistry.modules.first().writeCap)
  }

  @Test
  fun `ERP module descriptors have unique keys and capabilities`() {
    val keys = BankayErpRegistry.modules.map { it.key }
    val readCaps = BankayErpRegistry.modules.map { it.readCap }
    val writeCaps = BankayErpRegistry.modules.map { it.writeCap }

    assertEquals(keys.size, keys.toSet().size)
    assertEquals(readCaps.size, readCaps.toSet().size)
    assertEquals(writeCaps.size, writeCaps.toSet().size)
  }
}
