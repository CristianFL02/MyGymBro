package dam.com.tfg.mygymbro.mygymbro_api.autenticacion;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

@Configuration(proxyBeanMethods = false)
@EnableScheduling
@ConditionalOnProperty(name = "mygymbro.auth.session-cleanup-enabled", havingValue = "true", matchIfMissing = true)
public class LimpiezaSesiones {
    private final AuthService auth;

    public LimpiezaSesiones(AuthService auth) { this.auth = auth; }

    // Rechazar el token no depende de esta tarea: autenticar comprueba su vencimiento.
    // El retardo inicial permite que la aplicación termine de arrancar.
    @Scheduled(fixedDelayString = "PT1H", initialDelayString = "PT1H")
    public void limpiar() {
        auth.eliminarSesionesCaducadas();
    }
}
