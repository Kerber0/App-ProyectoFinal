package com.example.grupodorna.domain.model

fun validDeliveryId(value: String) = validDocumentId(value)
fun validDeliveryDate(value: String) = validDocumentDate(value)
fun validDeliveryRange(from: String, until: String) = validDocumentRange(from, until)