import scala.util.{Try, Success, Failure}

// 1.1 Función de orden superior: valida la entrada y aplica la estrategia recibida
def procesar_mensaje(mensaje: String, clave: Int, cifrado: (Char, Int) => Char): Try[String] = {
  if (mensaje == null || mensaje.trim.isEmpty) {
    Failure(new IllegalArgumentException("El texto de entrada no puede ser nulo ni estar vacío."))
  } else if (clave < -1000 || clave > 1000) {
    Failure(new IllegalArgumentException(s"La clave $clave está fuera del rango permitido (-1000 a 1000)."))
  } else {
    // Se envuelve `map` en `Try` para capturar excepciones lanzadas por la función `cifrado`
    Try(mensaje.map(c => cifrado(c, clave)))
  }
}

// 1.2 Función auxiliar: calcula el desplazamiento circular dentro de un alfabeto de 26 letras
def desplazar(c: Char, base: Char, k: Int): Char = (base + Math.floorMod(c - base + k, 26)).toChar

// 1.3 Estrategia de Cifrado César: desplaza letras A-Z y a-z; rechaza otros símbolos
def cifrado_cesar(c: Char, k: Int): Char = {
  if (c >= 'A' && c <= 'Z') desplazar(c, 'A', k)
  else if (c >= 'a' && c <= 'z') desplazar(c, 'a', k)
  else throw new IllegalArgumentException(s"Símbolo no admitido en Cifrado César: '$c'")
}

// 1.4 Estrategia de Cifrado XOR: opera a nivel de bits sobre el código ASCII del carácter
def cifrado_xor(c: Char, k: Int): Char = {
  if (k < 0 || k > 127)
    throw new IllegalArgumentException(s"Clave XOR fuera de rango ASCII (0 a 127): $k")
  if (c.toInt > 127)
    throw new IllegalArgumentException(s"Carácter fuera de tabla ASCII estándar: '$c'")
  (c.toInt ^ k).toChar
}

// ============================================================================
// 2. PRUEBAS DE CIFRADO Y DESCIFRADO
// ============================================================================

// 2.1 Caso César: cifrado con k = 3 y recuperación del texto original con k = -3
val cesar_cifrado = procesar_mensaje("FUNCIONAL", 3, cifrado_cesar)
val cesar_descifrado = cesar_cifrado.flatMap(t => procesar_mensaje(t, -3, cifrado_cesar))

// 2.2 Caso XOR: cifrado con k = 5 usando expresión lambda y operador `^`
val xor_cifrado = procesar_mensaje("scala", 5, (c, k) => (c.toInt ^ k).toChar)

// 2.3 Recuperación XOR: al aplicar la misma operación y clave dos veces vuelve el original
val xor_descifrado = xor_cifrado.flatMap(t => procesar_mensaje(t, 5, (c, k) => (c.toInt ^ k).toChar))

// ============================================================================
// 3. MANEJO DE ERRORES Y VALIDACIÓN DE CASOS LÍMITE
// ============================================================================

// 3.1 Formateador de resultados para distinguir ejecuciones exitosas de fallos controlados
def mostrar(r: Try[String]): String = r match {
  case Success(t) => s"Resultado válido: $t"
  case Failure(e) => s"Excepción controlada: ${e.getMessage}"
}

// 3.2 Salida de los casos exitosos
println("--- PRUEBAS EXITOSAS ---")
println(mostrar(cesar_cifrado))     // IXQFLRQDO
println(mostrar(cesar_descifrado))  // FUNCIONAL
println(mostrar(xor_cifrado))       // vfdid
println(mostrar(xor_descifrado))    // scala

// 3.3 Pruebas forzando errores para verificar la estabilidad del motor
println(mostrar(procesar_mensaje("", 3, cifrado_cesar)))             // Cadena vacía
println(mostrar(procesar_mensaje(null, 3, cifrado_cesar)))           // Referencia nula
println(mostrar(procesar_mensaje("HOLA", 999999, cifrado_cesar)))    // Clave fuera de límite
println(mostrar(procesar_mensaje("Hola a todos", 3, cifrado_cesar))) // Espacio no soportado en César
println(mostrar(procesar_mensaje("hola", 200, cifrado_xor)))         // Clave XOR mayor a 127
println(mostrar(procesar_mensaje("Ñaño", 5, cifrado_xor)))           // Carácter no ASCII ('Ñ')