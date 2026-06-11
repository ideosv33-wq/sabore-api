package com.sabore.plato;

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

    private static final String SELECT =
            "SELECT new com.sabore.plato.PlatoResponse(" +
                    "p.id, p.local.id, p.nombre, p.descripcion, p.precio, p.estaDisponible, p.rutaImagen) ";

    private static final String FROM =
            "FROM Plato p " +
                    "LEFT JOIN p.categorias cat ";

    private static final String WHERE =
            "WHERE p.local.id IN :localIds " +
                    "AND p.estaDisponible = true " +
                    "AND (CAST(:nombre AS string) IS NULL OR CAST(:nombre AS string) = '' " +
                    "     OR LOWER(p.nombre) LIKE CONCAT('%', LOWER(CAST(:nombre AS string)), '%') " +
                    "     OR LOWER(cat.nombre) LIKE CONCAT('%', LOWER(CAST(:nombre AS string)), '%')) " +
                    "AND (:minPrecio IS NULL OR p.precio >= :minPrecio) " +
                    "AND (:maxPrecio IS NULL OR p.precio <= :maxPrecio) ";

    private static final String GROUP_BY =
            "GROUP BY p.id, p.local.id, p.nombre, p.descripcion, p.precio, p.estaDisponible, p.rutaImagen ";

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
        String queryStr        = SELECT + FROM + WHERE + whereCategoria + GROUP_BY + orderBy;

        var query = em.createQuery(queryStr, PlatoResponse.class)
                .setParameter("localIds", localIds)
                .setParameter("nombre", filtro.getNombre())
                .setParameter("minPrecio", filtro.getMinPrecio())
                .setParameter("maxPrecio", filtro.getMaxPrecio())
                .setFirstResult((int) pageable.getOffset())
                .setMaxResults(pageable.getPageSize());

        if (tieneCategoria) {
            query.setParameter("categorias", filtro.getIdCategorias());
        }

        List<PlatoResponse> results = query.getResultList();
        long total = contarTotal(filtro, localIds, tieneCategoria);
        return new PageImpl<>(results, pageable, total);
    }

    private long contarTotal(FilterPlatoClienteDTO filtro, List<Long> localIds, boolean tieneCategoria) {
        String whereCategoria = tieneCategoria ? "AND cat.id IN :categorias " : "";
        String countQuery =
                "SELECT COUNT(DISTINCT p.id) FROM Plato p " +
                        "LEFT JOIN p.categorias cat " +
                        "WHERE p.local.id IN :localIds " +
                        "AND p.estaDisponible = true " +
                        "AND (CAST(:nombre AS string) IS NULL OR CAST(:nombre AS string) = '' " +
                        "     OR LOWER(p.nombre) LIKE CONCAT('%', LOWER(CAST(:nombre AS string)), '%') " +
                        "     OR LOWER(cat.nombre) LIKE CONCAT('%', LOWER(CAST(:nombre AS string)), '%')) " +
                        "AND (:minPrecio IS NULL OR p.precio >= :minPrecio) " +
                        "AND (:maxPrecio IS NULL OR p.precio <= :maxPrecio) " +
                        whereCategoria;

        var query = em.createQuery(countQuery, Long.class)
                .setParameter("localIds", localIds)
                .setParameter("nombre", filtro.getNombre())
                .setParameter("minPrecio", filtro.getMinPrecio())
                .setParameter("maxPrecio", filtro.getMaxPrecio());

        if (tieneCategoria) {
            query.setParameter("categorias", filtro.getIdCategorias());
        }

        return query.getSingleResult();
    }
}