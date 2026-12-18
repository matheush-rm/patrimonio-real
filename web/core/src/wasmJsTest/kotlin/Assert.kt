@file:Suppress("unused")

package org.junit

import kotlin.math.abs
import kotlin.test.fail

object Assert {
    fun assertEquals(expected: Any?, actual: Any?) = kotlin.test.assertEquals(expected, actual)
    fun assertEquals(message: String?, expected: Any?, actual: Any?) = kotlin.test.assertEquals(expected, actual, message)
    fun assertEquals(expected: Double, actual: Double, delta: Double) = assertEquals(null, expected, actual, delta)
    fun assertEquals(message: String?, expected: Double, actual: Double, delta: Double) {
        if (expected.compareTo(actual) == 0) return
        if (!(abs(expected - actual) <= delta)) fail("${message?.let { "$it " } ?: ""}esperado:<$expected> mas veio:<$actual>")
    }
    fun assertEquals(expected: Long, actual: Long) = kotlin.test.assertEquals(expected, actual)
    fun assertTrue(condition: Boolean) = kotlin.test.assertTrue(condition)
    fun assertTrue(message: String?, condition: Boolean) = kotlin.test.assertTrue(condition, message)
    fun assertFalse(condition: Boolean) = kotlin.test.assertFalse(condition)
    fun assertFalse(message: String?, condition: Boolean) = kotlin.test.assertFalse(condition, message)
    fun assertNull(obj: Any?) = kotlin.test.assertNull(obj)
    fun assertNull(message: String?, obj: Any?) = kotlin.test.assertNull(obj, message)
    fun assertNotNull(obj: Any?) { kotlin.test.assertNotNull(obj) }
    fun assertNotNull(message: String?, obj: Any?) { kotlin.test.assertNotNull(obj, message) }
}
