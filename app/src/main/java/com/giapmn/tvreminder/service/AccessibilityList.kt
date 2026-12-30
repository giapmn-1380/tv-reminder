package com.giapmn.tvreminder.service

/** Giá trị của `enabled_accessibility_services`: tên các dịch vụ đang bật, nối nhau bằng dấu hai chấm. */
class AccessibilityList private constructor(private val services: List<String>) {
    constructor(raw: String?) : this(raw.orEmpty().split(':').filter(String::isNotEmpty))

    operator fun contains(service: String): Boolean = services.any { it.isSameAs(service) }

    operator fun plus(service: String) = if (service in this) this else AccessibilityList(services + service)

    operator fun minus(service: String) = AccessibilityList(services.filterNot { it.isSameAs(service) })

    override fun toString(): String = services.joinToString(":")

    private fun String.isSameAs(other: String) = fullName() == other.fullName()

    /** Hệ thống có thể ghi rút gọn "goi/.Lop" thay cho "goi/goi.Lop". */
    private fun String.fullName(): String = replace("/.", "/${substringBefore('/')}.")
}
