package DAO;

import Aux.AtletaIncompletoListado;
import Connection.ConnectionManager;
import Logic.Inscripcion;
import Aux.InscripcionListado;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;

public class InscripcionDAO {

    public void insertar(Inscripcion inscripcion) {
        String sql = "INSERT INTO INSCRIPCION (id_atleta, id_comp, fecha_inicio_insc, resultado, esta_completa, cant_medallas, ci_entren) VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = ConnectionManager.getInstance().retrieveConnection(); PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, inscripcion.getIdAtleta());
            stmt.setString(2, inscripcion.getIdComp());
            stmt.setDate(3, java.sql.Date.valueOf(inscripcion.getFechaInicioReal()));
            stmt.setString(4, inscripcion.getResultado());
            stmt.setBoolean(5, inscripcion.isCompleta());
            stmt.setInt(6, inscripcion.getCantMedallas());

            // ci_entren puede ser null (si no tiene entrenador)
            if (inscripcion.getCiEntren() != null && !inscripcion.getCiEntren().isEmpty()) {
                stmt.setString(7, inscripcion.getCiEntren());
            } else {
                stmt.setNull(7, java.sql.Types.VARCHAR);
            }

            stmt.executeUpdate();

        } catch (SQLException e) {
            throw new RuntimeException("Error al insertar inscripción: " + e.getMessage(), e);
        }
    }

    public ArrayList<InscripcionListado> listarInscripciones() {
        ArrayList<InscripcionListado> lista = new ArrayList<>();
        String sql
                = "SELECT a.id_atleta, c.id_comp, "
                + "a.nombre_atl, a.apellidos_atl, "
                + "c.nombre_comp, "
                + "cd.nombre_ciudad, s.nombre_sede, "
                + "i.fecha_inicio_insc, i.fecha_fin_real, "
                + "i.resultado, i.cant_medallas, i.ci_entren "
                + "FROM INSCRIPCION i "
                + "JOIN ATLETA a ON i.id_atleta = a.id_atleta "
                + "JOIN COMPETENCIA c ON i.id_comp = c.id_comp "
                + "JOIN SEDE s ON c.id_sede = s.id_sede "
                + "JOIN CIUDAD cd ON s.id_ciudad = cd.id_ciudad "
                + "ORDER BY a.nombre_atl, c.nombre_comp";

        try (Connection conn = ConnectionManager.getInstance().retrieveConnection(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                String idAtleta = rs.getString("id_atleta");
                String idComp = rs.getString("id_comp");
                String nombreAtleta = rs.getString("nombre_atl") + " " + rs.getString("apellidos_atl");
                String nombreCompetencia = rs.getString("nombre_comp");
                String ciudad = rs.getString("nombre_ciudad");
                String sede = rs.getString("nombre_sede");

                LocalDate fechaInicio = rs.getDate("fecha_inicio_insc") != null
                        ? rs.getDate("fecha_inicio_insc").toLocalDate() : null;
                LocalDate fechaFin = rs.getDate("fecha_fin_real") != null
                        ? rs.getDate("fecha_fin_real").toLocalDate() : null;

                String resultado = rs.getString("resultado");
                int medallas = rs.getInt("cant_medallas");
                String entrenadorAsignado = (rs.getString("ci_entren") != null && !rs.getString("ci_entren").isEmpty())
                        ? "Sí" : "No";

                InscripcionListado inscripcion = new InscripcionListado(
                        idAtleta, idComp, nombreAtleta, nombreCompetencia,
                        ciudad, sede, fechaInicio, fechaFin, resultado, medallas, entrenadorAsignado
                );
                lista.add(inscripcion);
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error al listar inscripciones: " + e.getMessage(), e);
        }
        return lista;
    }

    public void actualizarInscripcion(String idAtleta, String idCompetencia, String ciEntren,
            String resultado, int medallas, LocalDate fechaFinReal) {
        String sql = "UPDATE INSCRIPCION SET ci_entren = ?, resultado = ?, cant_medallas = ?, fecha_fin_real = ? "
                + "WHERE id_atleta = ? AND id_comp = ?";
        try (Connection conn = ConnectionManager.getInstance().retrieveConnection(); PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, ciEntren);
            stmt.setString(2, resultado);
            stmt.setInt(3, medallas);
            stmt.setDate(4, fechaFinReal != null ? java.sql.Date.valueOf(fechaFinReal) : null);
            stmt.setString(5, idAtleta);
            stmt.setString(6, idCompetencia);
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Error al actualizar inscripción: " + e.getMessage(), e);
        }
    }

    public Inscripcion obtenerPorId(String idAtleta, String idComp) {
        String sql = "SELECT id_atleta, id_comp, fecha_inicio_insc, fecha_fin_real, resultado, esta_completa, cant_medallas, ci_entren "
                + "FROM INSCRIPCION WHERE id_atleta = ? AND id_comp = ?";
        try (Connection conn = ConnectionManager.getInstance().retrieveConnection(); PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, idAtleta);
            stmt.setString(2, idComp);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return new Inscripcion(
                        rs.getString("id_atleta"),
                        rs.getString("id_comp"),
                        rs.getDate("fecha_inicio_insc") != null ? rs.getDate("fecha_inicio_insc").toLocalDate() : null,
                        rs.getDate("fecha_fin_real") != null ? rs.getDate("fecha_fin_real").toLocalDate() : null,
                        rs.getString("resultado"),
                        rs.getBoolean("esta_completa"),
                        rs.getInt("cant_medallas"),
                        rs.getString("ci_entren")
                );
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al obtener inscripción: " + e.getMessage(), e);
        }
        return null;
    }

    public Object[] obtenerDatosInscripcion(String idAtleta, String idCompetencia) {
        String sql = "SELECT ci_entren, resultado, cant_medallas, fecha_fin_real "
                + "FROM INSCRIPCION WHERE id_atleta = ? AND id_comp = ?";
        try (Connection conn = ConnectionManager.getInstance().retrieveConnection(); PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, idAtleta);
            stmt.setString(2, idCompetencia);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return new Object[]{
                    rs.getString("ci_entren"),
                    rs.getString("resultado"),
                    rs.getInt("cant_medallas"),
                    rs.getDate("fecha_fin_real") != null ? rs.getDate("fecha_fin_real").toLocalDate() : null
                };
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al obtener inscripción: " + e.getMessage(), e);
        }
        return null;
    }

    public ArrayList<Inscripcion> listarInscripcionesPorAtleta(String idAtleta) {
        ArrayList<Inscripcion> lista = new ArrayList<>();
        String sql = "SELECT id_atleta, id_comp, fecha_inicio_insc, fecha_fin_real, resultado, esta_completa, cant_medallas, ci_entren "
                + "FROM INSCRIPCION WHERE id_atleta = ? ORDER BY fecha_inicio_insc DESC";
        try (Connection conn = ConnectionManager.getInstance().retrieveConnection(); PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, idAtleta);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                Inscripcion i = new Inscripcion(
                        rs.getString("id_atleta"),
                        rs.getString("id_comp"),
                        rs.getDate("fecha_inicio_insc") != null ? rs.getDate("fecha_inicio_insc").toLocalDate() : null,
                        rs.getDate("fecha_fin_real") != null ? rs.getDate("fecha_fin_real").toLocalDate() : null,
                        rs.getString("resultado"),
                        rs.getBoolean("esta_completa"),
                        rs.getInt("cant_medallas"),
                        rs.getString("ci_entren")
                );
                lista.add(i);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al listar inscripciones por atleta: " + e.getMessage(), e);
        }
        return lista;
    }

    // Reporte: Atletas incompletos
    public ArrayList<AtletaIncompletoListado> listarAtletasIncompletos() {
        ArrayList<AtletaIncompletoListado> lista = new ArrayList<>();
        String sql
                = "SELECT a.id_atleta, a.nombre_atl, a.apellidos_atl, "
                + "c.fecha_fin_prevista, i.resultado "
                + "FROM INSCRIPCION i "
                + "JOIN ATLETA a ON i.id_atleta = a.id_atleta "
                + "JOIN COMPETENCIA c ON i.id_comp = c.id_comp "
                + "WHERE (i.fecha_fin_real IS NULL AND c.fecha_fin_prevista < CURRENT_DATE) "
                + "   OR (i.fecha_fin_real > c.fecha_fin_prevista) "
                + "ORDER BY a.nombre_atl, c.fecha_fin_prevista";

        try (Connection conn = ConnectionManager.getInstance().retrieveConnection(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                String nombreCompleto = rs.getString("nombre_atl") + " " + rs.getString("apellidos_atl");
                lista.add(new AtletaIncompletoListado(
                        rs.getString("id_atleta"),
                        nombreCompleto,
                        rs.getDate("fecha_fin_prevista") != null ? rs.getDate("fecha_fin_prevista").toLocalDate() : null,
                        rs.getString("resultado") != null ? rs.getString("resultado") : "Sin resultado"
                ));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al listar atletas incompletos: " + e.getMessage(), e);
        }
        return lista;
    }
}
