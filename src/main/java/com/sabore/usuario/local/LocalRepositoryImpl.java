    package com.sabore.usuario.local;

    import com.sabore.enums.DisponibilidadLocal;
    import com.sabore.enums.EstadoLocal;
    import com.sabore.enums.EstadoUsuario;
    import com.sabore.enums.TipoCalificacion;
    import jakarta.persistence.EntityManager;
    import jakarta.persistence.PersistenceContext;
    import org.springframework.data.domain.Page;
    import org.springframework.data.domain.PageImpl;
    import org.springframework.data.domain.Pageable;
    import org.springframework.stereotype.Repository;
    import com.sabore.enums.LocalOrdenamiento;

    import java.util.List;

    @Repository
    public class LocalRepositoryImpl implements LocalRepositoryCustom {

        @PersistenceContext
        private EntityManager em;
        private static final TipoCalificacion tipoCalificacion = TipoCalificacion.CLIENTE_A_LOCAL;

        private static final String SELECT =
                "SELECT new com.sabore.usuario.local.SimpleLocalDTO(" +
                        "l.id, l.nombre, u.fotoPath, l.rangoKM, l.precioKM, l.estaDisponible, " +
                        "l.direccion.departamento, l.direccion.localidad, l.direccion.calle, " +
                        "l.direccion.numero, l.direccion.apto, AVG(CAST(c.valor AS Double)), COUNT(DISTINCT c.id), " +
                        "(6371 * acos(cos(radians(:lat)) * cos(radians(l.direccion.lat)) * cos(radians(l.direccion.lon) - radians(:lon)) + sin(radians(:lat)) * sin(radians(l.direccion.lat)))), " +
                        "  (CASE WHEN " +
                        "    (6371 * acos( " +
                        "      cos(radians(:lat)) * cos(radians(l.direccion.lat)) * " +
                        "      cos(radians(l.direccion.lon) - radians(:lon)) + " +
                        "      sin(radians(:lat)) * sin(radians(l.direccion.lat))" +
                        "    )) <= l.rangoKM" +
                        "  THEN true ELSE false END)  ) ";

        private static final String FROM = "FROM Local l " +
                "JOIN Usuario u ON u.id = l.id " +
                "LEFT JOIN l.calificaciones c ON c.tipo = com.sabore.enums.TipoCalificacion.CLIENTE_A_LOCAL " +
                "LEFT JOIN l.platos p " +
                "LEFT JOIN p.categorias cat ";

        static final String WHERE =
                "WHERE l.estaHabilitado = :habilitado " +
                        "AND l.estado = :estadoCuenta " +
                        "AND (:estaDisponible IS NULL OR l.estaDisponible = :estaDisponible) " +
                        "AND (c.tipo IS NULL OR c.tipo = :tipoCalificacion) " +
                        "AND (6371 * acos(cos(radians(:lat)) * cos(radians(l.direccion.lat)) * cos(radians(l.direccion.lon) - radians(:lon)) + sin(radians(:lat)) * sin(radians(l.direccion.lat)))) " +
                        "<= (CASE WHEN :dentroDeAlcance = false THEN 15.0 ELSE l.rangoKM END) " +
                        "AND (" +
                        "    CAST(:nombre AS string) IS NULL OR CAST(:nombre AS string) = '' " +
                        "    OR LOWER(l.nombre) LIKE CONCAT('%', LOWER(CAST(:nombre AS string)), '%') " +
                        "    OR LOWER(p.nombre) LIKE CONCAT('%', LOWER(CAST(:nombre AS string)), '%') " +
                        "    OR LOWER(cat.nombre) LIKE CONCAT('%', LOWER(CAST(:nombre AS string)), '%') " +
                        ") ";
        private static final String GROUP_BY = "GROUP BY l.id, l.nombre, u.fotoPath, l.rangoKM, l.precioKM, l.estaDisponible, l.direccion.departamento, l.direccion.localidad, l.direccion.calle, l.direccion.numero, l.direccion.apto ";

        private static final String ORDER_CERCANOS =
                "ORDER BY (6371 * acos(cos(radians(:lat)) * cos(radians(l.direccion.lat)) * cos(radians(l.direccion.lon) - radians(:lon)) + sin(radians(:lat)) * sin(radians(l.direccion.lat)))) ASC";

        private static final String ORDER_VALORADOS =
                "ORDER BY AVG(c.valor) DESC NULLS LAST";

        private static final String ORDER_RECOMENDADOS =
                "ORDER BY CASE WHEN count(DISTINCT c.id) > 0 THEN 0 ELSE 1 END ASC, ((CAST(COUNT(DISTINCT c.id) AS Double) / NULLIF(COUNT(DISTINCT c.id) + CAST(:umbral AS Double), 0)) * AVG(c.valor) + " +
                        "(CAST(:umbral AS Double) / NULLIF(COUNT(DISTINCT c.id) + CAST(:umbral AS Double), 0)) * :mediaGlobal) * 0.75 + " +
                        "(1.0 / (1.0 + NULLIF(6371 * acos(cos(radians(:lat)) * cos(radians(l.direccion.lat)) * cos(radians(l.direccion.lon) - radians(:lon)) + sin(radians(:lat)) * sin(radians(l.direccion.lat))), 0))) * 0.25 DESC";
        @Override
        public Page<SimpleLocalDTO> getLocalesFiltro(FilterSimpleLocalDTO filtro, Double lon, Double lat, Double umbral, Double avgPromedios, Pageable pageable) {
            String orderBy = switch (filtro.getOrdenamiento()) {
                case CERCANOS        -> ORDER_CERCANOS;
                case VALORADOS -> ORDER_VALORADOS;
                case RECOMENDADOS      -> ORDER_RECOMENDADOS;
            };

            boolean tieneCategoria = filtro.getIdCategorias() != null && !filtro.getIdCategorias().isEmpty();
            String whereCategoria  = tieneCategoria ? "AND cat.id IN :categorias " : "";
            String queryStr        = SELECT + FROM + WHERE + whereCategoria + GROUP_BY + orderBy;


            DisponibilidadLocal disponibilidadLocal = null;

            if(filtro.isSoloDisponibles()){
                disponibilidadLocal = DisponibilidadLocal.DISPONIBLE;
            }

            var query = em.createQuery(queryStr, SimpleLocalDTO.class)
                    .setParameter("nombre", filtro.getNombre())
                    .setParameter("tipoCalificacion", tipoCalificacion)
                    .setParameter("estaDisponible", disponibilidadLocal)
                    .setParameter("habilitado", EstadoLocal.HABILITADO)
                    .setParameter("estadoCuenta", EstadoUsuario.HABILITADO)
                    .setParameter("dentroDeAlcance", filtro.isDentroDeAlcance())
                    .setParameter("lat", lat)
                    .setParameter("lon", lon)
                    .setFirstResult((int) pageable.getOffset())
                    .setMaxResults(pageable.getPageSize());

            if(tieneCategoria){
                    query.setParameter("categorias", filtro.getIdCategorias());
            }
            // 💡 SOLUCIÓN 1: Solo inyectar estos parámetros si la query los necesita
            if (filtro.getOrdenamiento() == LocalOrdenamiento.RECOMENDADOS) {
                query.setParameter("umbral", umbral.longValue());
                query.setParameter("mediaGlobal", avgPromedios);
            }
            List<SimpleLocalDTO> results = query.getResultList();

            long total = contarTotal(filtro, lat, lon, tieneCategoria);
            return new PageImpl<>(results, pageable, total);
        }

        private long contarTotal(FilterSimpleLocalDTO filtro, Double lat, Double lon, boolean tieneCategoria) {
            String whereCategoria = tieneCategoria ? "AND cat.id IN :categorias " : "";

            String countQuery =
                    "SELECT COUNT(DISTINCT l.id) FROM Local l " +
                            "LEFT JOIN l.platos p LEFT JOIN p.categorias cat " +
                            "WHERE l.estaHabilitado = :habilitado " +
                            "AND l.estado = :estadoCuenta " +
                            "AND (:estaDisponible IS NULL OR l.estaDisponible = :estaDisponible) " +
                            whereCategoria +
                            "AND (6371 * acos(cos(radians(:lat)) * cos(radians(l.direccion.lat)) * cos(radians(l.direccion.lon) - radians(:lon)) + sin(radians(:lat)) * sin(radians(l.direccion.lat)))) " +
                            "<= (CASE WHEN :dentroDeAlcance = false THEN 15.0 ELSE l.rangoKM END) " +
                            "AND (CAST(:nombre AS string) IS NULL OR CAST(:nombre AS string) = '' " +
                            "OR LOWER(l.nombre) LIKE CONCAT('%', LOWER(CAST(:nombre AS string)), '%') " +
                            "OR LOWER(p.nombre) LIKE CONCAT('%', LOWER(CAST(:nombre AS string)), '%') " +
                            "OR LOWER(cat.nombre) LIKE CONCAT('%', LOWER(CAST(:nombre AS string)), '%')) ";

            DisponibilidadLocal disponibilidadLocal = filtro.isSoloDisponibles() ? DisponibilidadLocal.DISPONIBLE : null;

            var query = em.createQuery(countQuery, Long.class)
                    .setParameter("nombre", filtro.getNombre())
                    .setParameter("habilitado", EstadoLocal.HABILITADO)
                    .setParameter("estadoCuenta", EstadoUsuario.HABILITADO)
                    .setParameter("estaDisponible", disponibilidadLocal)
                    .setParameter("dentroDeAlcance", filtro.isDentroDeAlcance())
                    .setParameter("lat", lat)
                    .setParameter("lon", lon);

            if (tieneCategoria) {
                query.setParameter("categorias", filtro.getIdCategorias());
            }

            return query.getSingleResult();
        }
    }
