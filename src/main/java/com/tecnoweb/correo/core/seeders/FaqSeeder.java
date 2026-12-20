package com.tecnoweb.correo.core.seeders;

import com.tecnoweb.correo.core.logging.Logger;
import com.tecnoweb.correo.core.models.Faq;
import com.tecnoweb.correo.core.models.Usuario;
import com.tecnoweb.correo.core.seguridad.RolSistema;
import java.util.List;

public class FaqSeeder {
    private record PreguntaFrecuente(String pregunta, String respuesta) {
    }

    private static final List<PreguntaFrecuente> PREGUNTAS_FRECUENTES = List.of(
            new PreguntaFrecuente(
                    "Olvidé mi contraseña",
                    "Ingresa a la plataforma, pulsa 'Olvidé mi contraseña' e ingresa tu correo institucional. "
                            + "Recibirás un enlace para crear una nueva contraseña."),
            new PreguntaFrecuente(
                    "Cómo cambio mi contraseña",
                    "Ingresa a la plataforma, abre el menú de tu perfil, entra a 'Preferencias' y luego a "
                            + "'Cambiar contraseña'. Ingresa la contraseña actual y la nueva."),
            new PreguntaFrecuente(
                    "Cuándo aparecerá la materia que recién inscribí",
                    "Después de inscribirte, la materia puede tardar en sincronizarse con la plataforma. "
                            + "Si pasado un día hábil no la ves, abre un ticket indicando la materia y tu grupo."),
            new PreguntaFrecuente(
                    "Por qué mi cuenta está bloqueada",
                    "Tu cuenta puede bloquearse por varios intentos fallidos de ingreso. Espera unos minutos "
                            + "e intenta de nuevo; si sigue bloqueada, abre un ticket para que un técnico la revise."),
            new PreguntaFrecuente(
                    "No me llega el correo para recuperar mi contraseña",
                    "Revisa la carpeta de spam y confirma que usas tu correo institucional. Si pasados unos "
                            + "minutos no llega, abre un ticket para que un técnico verifique tu correo registrado."));

    private final Logger logger;

    public FaqSeeder(Logger logger) {
        this.logger = logger;
    }

    public void sembrarSiNoExiste() {
        Usuario autor = buscarAutor();
        List<Faq> existentes = Faq.listar();
        List<PreguntaFrecuente> faltantes = PREGUNTAS_FRECUENTES.stream()
                .filter(pregunta -> noExiste(existentes, pregunta))
                .toList();
        faltantes.forEach(pregunta -> crear(autor, pregunta));
        logger.informar("FAQ verificadas. FAQ nuevas insertadas: " + faltantes.size());
    }

    private Usuario buscarAutor() {
        return Usuario.listar().stream()
                .filter(usuario -> RolSistema.DIRECTOR.getCodigo().equals(usuario.getRolCodigo()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "No se encontró un usuario DIRECTOR. Ejecuta UsuarioSeeder primero."));
    }

    private boolean noExiste(List<Faq> existentes, PreguntaFrecuente pregunta) {
        return existentes.stream().noneMatch(faq -> faq.getPregunta().equalsIgnoreCase(pregunta.pregunta()));
    }

    private void crear(Usuario autor, PreguntaFrecuente pregunta) {
        Faq faq = new Faq();
        faq.setUsuario(autor);
        faq.setPregunta(pregunta.pregunta());
        faq.setRespuesta(pregunta.respuesta());
        faq.crear();
    }
}
