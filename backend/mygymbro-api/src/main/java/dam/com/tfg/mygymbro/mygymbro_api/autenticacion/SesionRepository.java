package dam.com.tfg.mygymbro.mygymbro_api.autenticacion;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SesionRepository extends JpaRepository<Sesion, String> {
    @Modifying(flushAutomatically = true)
    @Query("delete from Sesion s where s.usuario.id = :usuarioId")
    void eliminarPorUsuario(@Param("usuarioId") Long usuarioId);

    @Modifying(flushAutomatically = true)
    @Query("delete from Sesion s where s.expiraEn is null or s.expiraEn <= :ahora")
    int eliminarCaducadas(@Param("ahora") java.time.Instant ahora);
}
