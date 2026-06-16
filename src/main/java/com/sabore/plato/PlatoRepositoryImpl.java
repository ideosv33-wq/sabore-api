package com.sabore.plato;

import com.sabore.enums.EstadoLocal;
import com.sabore.plato.FilterPlatoClienteDTO;
import com.sabore.plato.PlatoResponse;
import com.sabore.plato.PlatoRepositoryCustom;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class PlatoRepositoryImpl implements PlatoRepositoryCustom {

    @PersistenceContext
    private EntityManager em;

    private static final String SELECT = "SELECT DISTINCT p ";

    private static final String FROM =
            "FROM Plato p " +
                    "LEFT JOIN FETCH p.categorias cat " +
                    "LEFT JOIN FETCH p.promociones prom ";

    private static final String WHERE =
            "WHERE p.local.id IN :localIds " +
                    "AND p.estaDisponible = true " +
                    "AND (CAST(:nombre AS string) IS NULL OR CAST(:nombre AS string) = '' " +
                    "     OR LOWER(p.nombre) LIKE CONCAT('%', LOWER(CAST(:nombre AS string)), '%') " +
                    "     OR LOWER(cat.nombre) LIKE CONCAT('%', LOWER(CAST(:nombre AS string)), '%')) " +
                    "AND (:minPrecio IS NULL OR p.precio >= :minPrecio) " +
                    "AND (:maxPrecio IS NULL OR p.precio <= :maxPrecio) ";

//    private static final String GROUP_BY =
//            "GROUP BY p.id, p.local.id, p.local.nombre, p.nombre, p.descripcion, p.precio, p.estaDisponible, p.rutaImagen ";

    private static final String ORDER_NOMBRE_ASC  = "ORDER BY p.nombre ASC";
    private static final String ORDER_PRECIO_ASC  = "ORDER BY p.precio ASC";
    private static final String ORDER_PRECIO_DESC = "ORDER BY p.precio DESC";

    @Override
    public Page<PlatoResponse> getPlatosFiltro(FilterPlatoClienteDTO filtro, List<Long> localIds, Pageable pageable) {
        String orderBy = switch (filtro.getOrdenamiento()) {
            case PRECIO_ASC  -> ORDER_PRECIO_ASC;
            case PRECIO_DESC -> ORDER_PRECIO_DESC;
            default          -> ORDER_NOMBRE_ASC;
        };

        boolean tieneCategoria = filtro.getIdCategorias() != null && !filtro.getIdCategorias().isEmpty();
        String whereCategoria  = tieneCategoria ? "AND cat.id IN :categorias " : "";

        // Added JOIN p.local l and AND l.estaHabilitado = :estado
        String queryStr = SELECT + FROM +
                "JOIN p.local l " +
                WHERE + whereCategoria +
                "AND l.estaHabilitado = :estado " +
                orderBy;

        var query = em.createQuery(queryStr, Plato.class)
                .setParameter("localIds", localIds)
                .setParameter("nombre", filtro.getNombre())
                .setParameter("minPrecio", filtro.getMinPrecio())
                .setParameter("maxPrecio", filtro.getMaxPrecio())
                .setParameter("estado", EstadoLocal.HABILITADO)
                .setFirstResult((int) pageable.getOffset())
                .setMaxResults(pageable.getPageSize());

        if (tieneCategoria) {
            query.setParameter("categorias", filtro.getIdCategorias());
        }

        List<Plato> platos = query.getResultList();
        List<PlatoResponse> results = platos.stream()
                .map(PlatoResponse::from)
                .toList();
        long total = contarTotal(filtro, localIds, tieneCategoria);
        return new PageImpl<>(results, pageable, total);
    }

    private long contarTotal(FilterPlatoClienteDTO filtro, List<Long> localIds, boolean tieneCategoria) {
        String whereCategoria = tieneCategoria ? "AND cat.id IN :categorias " : "";
        String countQuery =
                "SELECT COUNT(DISTINCT p.id) FROM Plato p " +
                        "LEFT JOIN p.categorias cat " +
                        "JOIN p.local l " +   // added join
                        "WHERE p.local.id IN :localIds " +
                        "AND p.estaDisponible = true " +
                        "AND (CAST(:nombre AS string) IS NULL OR CAST(:nombre AS string) = '' " +
                        "     OR LOWER(p.nombre) LIKE CONCAT('%', LOWER(CAST(:nombre AS string)), '%') " +
                        "     OR LOWER(cat.nombre) LIKE CONCAT('%', LOWER(CAST(:nombre AS string)), '%')) " +
                        "AND (:minPrecio IS NULL OR p.precio >= :minPrecio) " +
                        "AND (:maxPrecio IS NULL OR p.precio <= :maxPrecio) " +
                        "AND l.estaHabilitado = :estado " +  // added condition
                        whereCategoria;

        var query = em.createQuery(countQuery, Long.class)
                .setParameter("localIds", localIds)
                .setParameter("nombre", filtro.getNombre())
                .setParameter("minPrecio", filtro.getMinPrecio())
                .setParameter("maxPrecio", filtro.getMaxPrecio())
                .setParameter("estado", EstadoLocal.HABILITADO);

        if (tieneCategoria) {
            query.setParameter("categorias", filtro.getIdCategorias());
        }

        return query.getSingleResult();
    }
}