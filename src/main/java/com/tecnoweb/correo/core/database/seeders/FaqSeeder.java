package com.tecnoweb.correo.core.database.seeders;

import com.tecnoweb.correo.core.database.ConexionBd;
import com.tecnoweb.correo.core.database.models.Faq;
import com.tecnoweb.correo.core.logging.Bitacora;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import java.util.List;

/**
 * Inserta las preguntas frecuentes iniciales en la tabla {@code faq} si aun no existen.
 */
public final class FaqSeeder {

    private static final String ORIGEN_LOG = "FAQ_SEEDER";

    private record DefinicionFaq(String pregunta, String respuesta) {
    }

    private static final List<DefinicionFaq> FAQS_POR_DEFECTO = List.of(
            new DefinicionFaq(
                    "Olvide mi contrasena",
                    "Ingresa a la plataforma, pulsa 'Olvide mi contrasena' e ingresa tu correo institucional. "
                            + "Recibiras un enlace para crear una nueva contrasena."),
            new DefinicionFaq(
                    "Como cambio mi contrasena",
                    "Ingresa a la plataforma, abre el menu de tu perfil, entra a 'Preferencias' y luego a "
                            + "'Cambiar contrasena'. Ingresa la contrasena actual y la nueva."),
            new DefinicionFaq(
                    "Cuando aparecera la materia que recien inscribi",
                    "Despues de inscribirte, la materia puede tardar en sincronizarse con la plataforma. "
                            + "Si pasado un dia habil no la ves, abre un ticket indicando la materia y tu grupo."),
            new DefinicionFaq(
                    "Por que mi cuenta esta bloqueada",
                    "Tu cuenta puede bloquearse por varios intentos fallidos de ingreso. Espera unos minutos "
                            + "e intenta de nuevo; si sigue bloqueada, abre un ticket para que un tecnico la revise."),
            new DefinicionFaq(
                    "No me llega el correo para recuperar mi contrasena",
                    "Revisa la carpeta de spam y confirma que usas tu correo institucional. Si pasados unos "
                            + "minutos no llega, abre un ticket para que un tecnico verifique tu correo registrado.")
    );

    private FaqSeeder() {
    }

    public static void sembrarSiNoExiste() {
        EntityManager gestor = ConexionBd.getGestorEntidades();
        EntityTransaction transaccion = gestor.getTransaction();
        int creadas = 0;

        try {
            transaccion.begin();
            for (DefinicionFaq definicion : FAQS_POR_DEFECTO) {
                Long existentes = gestor.createQuery(
                                "SELECT COUNT(f) FROM Faq f WHERE LOWER(f.pregunta) = LOWER(:pregunta)",
                                Long.class)
                        .setParameter("pregunta", definicion.pregunta())
                        .getSingleResult();

                if (existentes == 0L) {
                    Faq faq = new Faq();
                    faq.setPregunta(definicion.pregunta());
                    faq.setRespuesta(definicion.respuesta());
                    faq.setActivo(true);
                    gestor.persist(faq);
                    creadas++;
                }
            }
            transaccion.commit();
            Bitacora.informar(ORIGEN_LOG, "FAQ verificadas. FAQ nuevas insertadas: " + creadas);
        } catch (RuntimeException ex) {
            if (transaccion.isActive()) {
                transaccion.rollback();
            }
            throw ex;
        } finally {
            gestor.close();
        }
    }
}
