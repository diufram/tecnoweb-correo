package com.tecnoweb.correo.modules.interaccion;

import com.tecnoweb.correo.core.models.Faq;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Base de conocimiento hecha con las FAQ activas. Las guarda en memoria unos minutos para no consultar la base en
 * cada mensaje, y puntúa cada una por las palabras que comparte con la consulta (sin tildes, sin palabras vacías y
 * comparando solo el comienzo de cada palabra, para que "tarea" y "tareas" coincidan).
 */
public class ConocimientoFaq implements BaseDeConocimiento {
    static final Duration CADUCIDAD = Duration.ofMinutes(5);
    static final int PUNTAJE_MINIMO = 2;

    private static final int PUNTOS_EN_PREGUNTA = 2;
    private static final int PUNTOS_EN_RESPUESTA = 1;
    private static final int LARGO_MINIMO_DE_PALABRA = 3;
    private static final int LARGO_DE_RAIZ = 5;
    private static final Set<String> PALABRAS_VACIAS = Set.of(
            "que", "como", "para", "por", "con", "sin", "una", "uno", "unos", "unas", "los", "las", "del", "mis",
            "sus", "mas", "pero", "esta", "este", "esto", "esos", "esas", "hay", "ser", "soy", "tengo", "tiene",
            "puedo", "quiero", "necesito", "hola", "buenas", "buenos", "dias", "tardes", "noches", "favor",
            "cuando", "donde", "cual", "sobre", "muy", "nos", "les", "ese", "esa", "mil", "hacer", "problema");

    private record Entrada(Long id, String pregunta, String respuesta, Set<String> raicesDePregunta,
            Set<String> raicesDeRespuesta) {
    }

    private final Supplier<List<Faq>> origen;
    private final Supplier<Instant> reloj;
    private List<Entrada> entradas = List.of();
    private Instant cargadoEn;

    public ConocimientoFaq() {
        this(Faq::listarActivas, Instant::now);
    }

    ConocimientoFaq(Supplier<List<Faq>> origen, Supplier<Instant> reloj) {
        this.origen = origen;
        this.reloj = reloj;
    }

    @Override
    public List<EntradaDeConocimiento> buscar(String consulta, int maximo) {
        Set<String> raicesDeConsulta = raices(consulta);
        return cargar().stream()
                .map(entrada -> new EntradaDeConocimiento(entrada.id(), entrada.pregunta(), entrada.respuesta(),
                        puntuar(entrada, raicesDeConsulta)))
                .filter(resultado -> resultado.puntaje() >= PUNTAJE_MINIMO)
                .sorted(Comparator.comparingInt(EntradaDeConocimiento::puntaje).reversed())
                .limit(maximo)
                .toList();
    }

    private synchronized List<Entrada> cargar() {
        Instant ahora = reloj.get();
        if (cargadoEn == null || ahora.isAfter(cargadoEn.plus(CADUCIDAD))) {
            entradas = origen.get().stream()
                    .map(faq -> new Entrada(faq.getId(), faq.getPregunta(), faq.getRespuesta(),
                            raices(faq.getPregunta()), raices(faq.getRespuesta())))
                    .toList();
            cargadoEn = ahora;
        }
        return entradas;
    }

    private int puntuar(Entrada entrada, Set<String> raicesDeConsulta) {
        int puntaje = 0;
        for (String raiz : raicesDeConsulta) {
            if (entrada.raicesDePregunta().contains(raiz)) {
                puntaje += PUNTOS_EN_PREGUNTA;
            } else if (entrada.raicesDeRespuesta().contains(raiz)) {
                puntaje += PUNTOS_EN_RESPUESTA;
            }
        }
        return puntaje;
    }

    private static Set<String> raices(String texto) {
        Set<String> raices = new HashSet<>();
        if (texto == null) {
            return raices;
        }
        Arrays.stream(PalabrasDeCierre.normalizar(texto).split("[^a-z0-9]+"))
                .filter(palabra -> palabra.length() >= LARGO_MINIMO_DE_PALABRA)
                .filter(palabra -> !PALABRAS_VACIAS.contains(palabra))
                .map(palabra -> palabra.substring(0, Math.min(palabra.length(), LARGO_DE_RAIZ)))
                .forEach(raices::add);
        return raices;
    }
}
