package com.example.gsm.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

// 3 niveles consistentes de radios estilo iOS: chips/inputs (10), botones/filas (14), tarjetas/sheets (20)
val GsmShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp)
)
