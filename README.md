# Mini Proyecto: Higher Order Functions en Criptografía

**Programación Funcional y Reactiva**

---

## Objetivos

- Aplicar los conocimientos sobre funciones de orden superior (*Higher Order Functions*).
- Utilizar funciones como parámetros para definir estrategias de cifrado dinámicas.
- Implementar operaciones de transformación sobre colecciones inmutables (`map`).
- Implementar un manejo adecuado de excepciones y validación de datos.

---

## 1. Implementación de funciones

Una **función de orden superior** es aquella que recibe otras funciones como argumento o devuelve una función como resultado. En este proyecto, el motor `procesar_mensaje` recibe una función de transformación con firma `(Char, Int) => Char`, lo que permite intercambiar algoritmos de cifrado sin modificar la lógica central del procesador.

Para transformar el texto se emplea **`map`**, que aplica la función recibida sobre cada carácter de la cadena inmutable y genera un nuevo `String`, evitando bucles imperativos y estados mutables.

Para la gestión de errores se utiliza **`Try`**, que encapsula operaciones susceptibles a fallar: retorna `Success(resultado)` cuando la ejecución es válida y `Failure(excepcion)` cuando ocurre algún error de validación o transformación.

```scala
import scala.util.{Try, Success, Failure}

// 1.1 Función de orden superior: valida la entrada y aplica la estrategia recibida
def procesar_mensaje(
    mensaje: String,
    clave: Int,
    cifrado: (Char, Int) => Char
): Try[String] = {
  if (mensaje == null || mensaje.trim.isEmpty) {
    Failure(new IllegalArgumentException("El texto de entrada no puede ser nulo ni estar vacío."))
  } else if (clave < -1000 || clave > 1000) {
    Failure(new IllegalArgumentException(s"La clave $clave está fuera del rango permitido (-1000 a 1000)."))
  } else {
    // Se envuelve `map` en `Try` para capturar excepciones lanzadas por la función `cifrado`
    Try(mensaje.map(c => cifrado(c, clave)))
  }
}
```

### Cifrado César

Desplaza cada carácter alfabético un número fijo de `k` posiciones dentro del alfabeto inglés de 26 letras:

```text
E(x, k) = (pos(x) + k) mod 26
```

Para recuperar el mensaje original se aplica la clave opuesta `-k`. Dado que el operador `%` en Scala conserva el signo del dividendo al operar con negativos, se utiliza `Math.floorMod` para asegurar que el índice resultante siempre se mantenga entre `0` y `25`.

```scala
// 1.2 Función auxiliar: calcula el desplazamiento circular dentro de un alfabeto de 26 letras
def desplazar(c: Char, base: Char, k: Int): Char =
  (base + Math.floorMod(c - base + k, 26)).toChar

// 1.3 Estrategia de Cifrado César: desplaza letras A-Z y a-z; rechaza otros símbolos
def cifrado_cesar(c: Char, k: Int): Char = {
  if (c >= 'A' && c <= 'Z') desplazar(c, 'A', k)
  else if (c >= 'a' && c <= 'z') desplazar(c, 'a', k)
  else throw new IllegalArgumentException(s"Símbolo no admitido en Cifrado César: '$c'")
}
```

Ejemplo paso a paso con `"AD"` y `k = 1`: `'A' (0) → (0 + 1) mod 26 = 1 → 'B'` y `'D' (3) → (3 + 1) mod 26 = 4 → 'E'`, obteniendo `"BE"`.

### Cifrado XOR

Aplica la operación lógica *Exclusive OR* (`^`) bit a bit entre el código numérico ASCII del carácter y la clave entera `k`:

```text
E(x, k) = ASCII(x) ⊕ k
```

Debido a la propiedad involutiva de XOR (`(a ⊕ k) ⊕ k = a`), volver a ejecutar la misma operación sobre el texto cifrado usando exactamente la misma clave restaura el carácter original.

```scala
// 1.4 Estrategia de Cifrado XOR: opera a nivel de bits sobre el código ASCII del carácter
def cifrado_xor(c: Char, k: Int): Char = {
  if (k < 0 || k > 127)
    throw new IllegalArgumentException(s"Clave XOR fuera de rango ASCII (0 a 127): $k")
  if (c.toInt > 127)
    throw new IllegalArgumentException(s"Carácter fuera de tabla ASCII estándar: '$c'")
  (c.toInt ^ k).toChar
}
```

---

## 2. Pruebas de cifrado y descifrado

### Caso César: `"FUNCIONAL"` con `k = 3`

```scala
// 2.1 Caso César: cifrado con k = 3 y recuperación del texto original con k = -3
val cesar_cifrado = procesar_mensaje("FUNCIONAL", 3, cifrado_cesar)
// Salida: Success(IXQFLRQDO)

val cesar_descifrado = cesar_cifrado.flatMap(t => procesar_mensaje(t, -3, cifrado_cesar))
// Salida: Success(FUNCIONAL)
```

| Original | F | U | N | C | I | O | N | A | L |
|:--------:|:-:|:-:|:-:|:-:|:-:|:-:|:-:|:-:|:-:|
| **Cifrado (`k = 3`)** | **I** | **X** | **Q** | **F** | **L** | **R** | **Q** | **D** | **O** |

### Caso XOR: `"scala"` con `k = 5`

Cálculo binario detallado para el primer carácter `'s'`:
- Código ASCII de `'s'`: `115` (`0111 0011` en binario)
- Clave `k = 5`: `5` (`0000 0101` en binario)
- Operación `115 ^ 5`: `0111 0011 ⊕ 0000 0101 = 0111 0110` → `118` → `'v'`

```scala
// 2.2 Caso XOR: cifrado con k = 5 usando expresión lambda y operador `^`
val xor_cifrado = procesar_mensaje("scala", 5, (c, k) => (c.toInt ^ k).toChar)
// Salida: Success(vfdid)

// 2.3 Recuperación XOR: al aplicar la misma operación y clave dos veces vuelve el original
val xor_descifrado = xor_cifrado.flatMap(t => procesar_mensaje(t, 5, (c, k) => (c.toInt ^ k).toChar))
// Salida: Success(scala)
```

| Carácter | ASCII | Operación XOR (`k = 5`) | ASCII Resultante | Carácter Cifrado |
|:--------:|:-----:|:-----------------------:|:----------------:|:----------------:|
| `s` | 115 | `115 ⊕ 5` | 118 | `v` |
| `c` | 99 | `99 ⊕ 5` | 102 | `f` |
| `a` | 97 | `97 ⊕ 5` | 100 | `d` |
| `l` | 108 | `108 ⊕ 5` | 105 | `i` |
| `a` | 97 | `97 ⊕ 5` | 100 | `d` |

---

## 3. Manejo de errores

El motor contempla tres escenarios principales de fallo: cadenas **nulas o vacías**, **claves fuera de rango** y **caracteres no soportados** por el algoritmo seleccionado. Gracias a `Try` y al *pattern matching* sobre `Success` y `Failure`, las excepciones se controlan sin interrumpir la ejecución del programa.

```scala
// 3.1 Formateador de resultados para distinguir ejecuciones exitosas de fallos controlados
def mostrar(r: Try[String]): String = r match {
  case Success(t) => s"Resultado válido: $t"
  case Failure(e) => s"Excepción controlada: ${e.getMessage}"
}

// 3.3 Pruebas forzando errores para verificar la estabilidad del motor
println(mostrar(procesar_mensaje("", 3, cifrado_cesar)))             // Excepción controlada: El texto de entrada no puede ser nulo ni estar vacío.
println(mostrar(procesar_mensaje(null, 3, cifrado_cesar)))           // Excepción controlada: El texto de entrada no puede ser nulo ni estar vacío.
println(mostrar(procesar_mensaje("HOLA", 999999, cifrado_cesar)))    // Excepción controlada: La clave 999999 está fuera del rango permitido (-1000 a 1000).
println(mostrar(procesar_mensaje("Hola a todos", 3, cifrado_cesar))) // Excepción controlada: Símbolo no admitido en Cifrado César: ' '
println(mostrar(procesar_mensaje("hola", 200, cifrado_xor)))         // Excepción controlada: Clave XOR fuera de rango ASCII (0 a 127): 200
println(mostrar(procesar_mensaje("Ñaño", 5, cifrado_xor)))           // Excepción controlada: Carácter fuera de tabla ASCII estándar: 'Ñ'
```

![Salida de consola con pruebas y manejo de errores](Capturas/Captura.png)

---

## Preguntas para reflexionar

**¿Por qué el método XOR es su propia función inversa utilizando el mismo operador `^`, mientras que el César requiere invertir el signo de la clave?**

Porque la operación XOR es conmutativa, asociativa y cumple que cualquier bit operado consigo mismo da `0` (`k ⊕ k = 0`), y cualquier valor operado con `0` queda intacto (`x ⊕ 0 = x`). Al aplicar la clave dos veces se cumple `(x ⊕ k) ⊕ k = x ⊕ (k ⊕ k) = x ⊕ 0 = x`, revirtiendo exactamente los bits modificados. En cambio, el cifrado César realiza una suma modular (`(x + k) mod 26`) que desplaza posiciones en un sentido; para volver a la posición inicial es necesario aplicar la operación aritmética opuesta, es decir, restar `k` (sumar `-k`).

**¿Qué ventajas ofrece el uso de `map` sobre un bucle `for` tradicional en este contexto?**

`map` abstrae la iteración y aplica la transformación de manera declarativa sobre cada carácter, devolviendo una nueva colección inmutable sin necesidad de índices, acumuladores ni variables mutables (`var`). Esto reduce errores de recorrido, facilita la composición con otras operaciones funcionales (como `Try` y `flatMap`) y mantiene el código más conciso, legible y seguro frente a efectos secundarios.

**¿Cómo ayuda el tipado estático a prevenir errores al pasar funciones como argumentos?**

El compilador de Scala verifica en tiempo de compilación que cualquier función o expresión lambda entregada a `procesar_mensaje` respete estrictamente la firma `(Char, Int) => Char`. Si se intenta pasar una función con un número incorrecto de parámetros o con tipos incompatibles (por ejemplo, que reciba un `String` o devuelva un `Int` en lugar de `Char`), el programa ni siquiera compila, evitando fallos en tiempo de ejecución y garantizando contratos claros entre el motor y sus estrategias de cifrado.
