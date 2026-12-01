package DAO;

import Connection.ConnectionManager;
import Logic.Competencia;
import java.sql.*;
import java.util.ArrayList;
import Aux.CompetenciaListado;
import Aux.ResultadoMensual;
import Aux.ResumenCiudadSede;
import Aux.ResumenPaisListado;
import Aux.SituacionCompListado;
import java.util.List;

public class CompetenciaDAO {

    public void insertar(Competencia competencia) {
        String sql = "INSERT INTO COMPETENCIA (id_comp, nombre_comp, estado, fecha_inicio_comp, fecha_fin_prevista, id_sede) VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection conn = ConnectionManager.getInstance().retrieveConnection(); PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, competencia.getId());
            stmt.setString(2, competencia.getNombre());
            stmt.setString(3, competencia.getEstado());
            stmt.setDate(4, java.sql.Date.valueOf(competencia.getFechaInicioPrevista()));
            stmt.setDate(5, java.sql.Date.valueOf(competencia.getFechaFinPrevista()));
            stmt.setString(6, competencia.getIdSede());
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Error al insertar competencia: " + e.getMessage(), e);
        }
    }

    public ArrayList<Competencia> listar() {
        ArrayList<Competencia> lista = new ArrayList<>();
        String sql = "SELECT id_comp, nombre_comp, estado, fecha_inicio_comp, fecha_fin_prevista, id_sede FROM COMPETENCIA ORDER BY nombre_comp";

        try (Connection conn = ConnectionManager.getInstance().retrieveConnection(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                Competencia c = new Competencia(
                        rs.getString("id_comp"),
                        rs.getString("nombre_comp"),
                        rs.getString("estado"),
                        rs.getDate("fecha_inicio_comp").toLocalDate(),
                        rs.getDate("fecha_fin_prevista").toLocalDate(),
                        rs.getString("id_sede")
                );
                lista.add(c);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al listar competencias: " + e.getMessage(), e);
        }
        return lista;
    }

    public void modificar(Competencia competencia) {
        String sql = "UPDATE COMPETENCIA SET nombre_comp = ?, estado = ?, fecha_inicio_comp = ?, fecha_fin_prevista = ?, id_sede = ? WHERE id_comp = ?";
        try (Connection conn = ConnectionManager.getInstance().retrieveConnection(); PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, competencia.getNombre());
            stmt.setString(2, competencia.getEstado());  // ← Agregar estado
            stmt.setDate(3, java.sql.Date.valueOf(competencia.getFechaInicioPrevista()));
            stmt.setDate(4, java.sql.Date.valueOf(competencia.getFechaFinPrevista()));
            stmt.setString(5, competencia.getIdSede());
            stmt.setString(6, competencia.getId());
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Error al modificar competencia: " + e.getMessage(), e);
        }
    }

    public void eliminar(String idComp) {
        String sql = "DELETE FROM COMPETENCIA WHERE id_comp = ?";
        try (Connection conn = ConnectionManager.getInstance().retrieveConnection(); PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, idComp);
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Error al eliminar competencia: " + e.getMessage(), e);
        }
    }

    public Competencia obtenerPorId(String idComp) {
        Competencia comp = null;
        String sql = "SELECT id_comp, nombre_comp, estado, fecha_inicio_comp, fecha_fin_prevista, id_sede FROM COMPETENCIA WHERE id_comp = ?";
        try (Connection conn = ConnectionManager.getInstance().retrieveConnection(); PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, idComp);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                comp = new Competencia(
                        rs.getString("id_comp"),
                        rs.getString("nombre_comp"),
                        rs.getString("estado"),
                        rs.getDate("fecha_inicio_comp").toLocalDate(),
                        rs.getDate("fecha_fin_prevista").toLocalDate(),
                        rs.getString("id_sede")
                );
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al obtener competencia: " + e.getMessage(), e);
        }
        return comp;
    }

    public ArrayList<Competencia> listarProgramadas() {
        ArrayList<Competencia> lista = new ArrayList<>();
        String sql = "SELECT id_comp, nombre_comp, fecha_inicio_comp, fecha_fin_prevista, id_sede "
                + "FROM COMPETENCIA WHERE estado = 'Programada' ORDER BY fecha_inicio_comp";

        try (Connection conn = ConnectionManager.getInstance().retrieveConnection(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                Competencia c = new Competencia(
                        rs.getString("id_comp"),
                        rs.getString("nombre_comp"),
                        "Programada", // estado (aunque ya sabemos que es Programada)
                        rs.getDate("fecha_inicio_comp").toLocalDate(),
                        rs.getDate("fecha_fin_prevista").toLocalDate(),
                        rs.getString("id_sede")
                );
                lista.add(c);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al listar competencias programadas: " + e.getMessage(), e);
        }
        return lista;
    }

    // Reporte: Listado de competencias con cantidad de participantes
    public ArrayList<CompetenciaListado> listarConParticipantes() {
        ArrayList<CompetenciaListado> lista = new ArrayList<>();
        String sql
                = "SELECT c.id_comp, c.nombre_comp, c.estado, "
                + "cd.nombre_ciudad, s.nombre_sede, "
                + "COUNT(DISTINCT i.id_atleta) as participantes "
                + "FROM COMPETENCIA c "
                + "JOIN SEDE s ON c.id_sede = s.id_sede "
                + "JOIN CIUDAD cd ON s.id_ciudad = cd.id_ciudad "
                + "LEFT JOIN INSCRIPCION i ON c.id_comp = i.id_comp "
                + "GROUP BY c.id_comp, c.nombre_comp, c.estado, cd.nombre_ciudad, s.nombre_sede "
                + "ORDER BY c.nombre_comp";

        try (Connection conn = ConnectionManager.getInstance().retrieveConnection(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                lista.add(new CompetenciaListado(
                        rs.getString("id_comp"),
                        rs.getString("nombre_comp"),
                        rs.getString("nombre_ciudad"),
                        rs.getString("nombre_sede"),
                        rs.getString("estado"),
                        rs.getInt("participantes")
                ));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al listar competencias: " + e.getMessage(), e);
        }
        return lista;
    }

    //Reporte: Resumen por Ciudades y Sedes
    public ArrayList<ResumenCiudadSede> listarResumenCiudadSede() {
        ArrayList<ResumenCiudadSede> lista = new ArrayList<>();
        String sql
                = "SELECT cd.id_ciudad, cd.nombre_ciudad, "
                + "s.id_sede, s.nombre_sede, "
                + "COUNT(DISTINCT c.id_comp) as cantidad_competencias, "
                + "COUNT(DISTINCT i.id_atleta) as total_participantes, "
                + "COALESCE(SUM(i.cant_medallas), 0) as total_medallas "
                + "FROM CIUDAD cd "
                + "JOIN SEDE s ON cd.id_ciudad = s.id_ciudad "
                + "JOIN COMPETENCIA c ON s.id_sede = c.id_sede "
                + "LEFT JOIN INSCRIPCION i ON c.id_comp = i.id_comp "
                + "GROUP BY cd.id_ciudad, cd.nombre_ciudad, s.id_sede, s.nombre_sede "
                + "ORDER BY cd.nombre_ciudad, s.nombre_sede";

        try (Connection conn = ConnectionManager.getInstance().retrieveConnection(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                lista.add(new ResumenCiudadSede(
                        rs.getString("id_ciudad"),
                        rs.getString("nombre_ciudad"),
                        rs.getString("id_sede"),
                        rs.getString("nombre_sede"),
                        rs.getInt("cantidad_competencias"),
                        rs.getInt("total_participantes"),
                        rs.getInt("total_medallas")
                ));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al generar resumen por ciudad y sede: " + e.getMessage(), e);
        }
        return lista;
    }

    //Reporte: Situacion de Competencias
    public ArrayList<SituacionCompListado> listarSituacionCompetencias() {
        ArrayList<SituacionCompListado> lista = new ArrayList<>();
        String sql
                = "SELECT c.id_comp, c.nombre_comp, c.estado, c.fecha_fin_prevista, "
                + "cd.nombre_ciudad "
                + "FROM COMPETENCIA c "
                + "JOIN SEDE s ON c.id_sede = s.id_sede "
                + "JOIN CIUDAD cd ON s.id_ciudad = cd.id_ciudad "
                + "ORDER BY c.nombre_comp";

        try (Connection conn = ConnectionManager.getInstance().retrieveConnection(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                lista.add(new SituacionCompListado(
                        rs.getString("id_comp"),
                        rs.getString("nombre_comp"),
                        rs.getString("nombre_ciudad"),
                        rs.getString("estado"),
                        rs.getDate("fecha_fin_prevista") != null ? rs.getDate("fecha_fin_prevista").toLocalDate() : null
                ));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al listar situación de competencias: " + e.getMessage(), e);
        }
        return lista;
    }

    //Reporte: Resumen de Competencias por Pais
    public ArrayList<ResumenPaisListado> listarResumenPorPais() {
        ArrayList<ResumenPaisListado> lista = new ArrayList<>();
        String sql
                = "SELECT p.id_pais, p.nombre_pais, "
                + "cd.id_ciudad, cd.nombre_ciudad, "
                + "s.id_sede, s.nombre_sede, "
                + "c.id_comp, c.nombre_comp, c.estado, "
                + "COUNT(DISTINCT i.id_atleta) as total_participantes, "
                + "COALESCE(SUM(i.cant_medallas), 0) as total_medallas, "
                + "MAX(CASE WHEN i.resultado = 'Ganador' THEN a.nombre_atl || ' ' || a.apellidos_atl END) AS ganador, "
                + "MAX(CASE WHEN i.resultado = 'Finalista' THEN a.nombre_atl || ' ' || a.apellidos_atl END) AS finalista "
                + "FROM PAIS p "
                + "JOIN CIUDAD cd ON p.id_pais = cd.id_pais "
                + "JOIN SEDE s ON cd.id_ciudad = s.id_ciudad "
                + "JOIN COMPETENCIA c ON s.id_sede = c.id_sede "
                + "LEFT JOIN INSCRIPCION i ON c.id_comp = i.id_comp "
                + "LEFT JOIN ATLETA a ON i.id_atleta = a.id_atleta "
                + "GROUP BY p.id_pais, p.nombre_pais, cd.id_ciudad, cd.nombre_ciudad, "
                + "s.id_sede, s.nombre_sede, c.id_comp, c.nombre_comp, c.estado "
                + "ORDER BY p.nombre_pais, cd.nombre_ciudad, s.nombre_sede, c.nombre_comp";

        try (Connection conn = ConnectionManager.getInstance().retrieveConnection(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                lista.add(new ResumenPaisListado(
                        rs.getString("id_pais"),
                        rs.getString("nombre_pais"),
                        rs.getString("id_ciudad"),
                        rs.getString("nombre_ciudad"),
                        rs.getString("id_sede"),
                        rs.getString("nombre_sede"),
                        rs.getString("nombre_comp"),
                        rs.getString("estado"),
                        rs.getString("ganador"),
                        rs.getString("finalista"),
                        rs.getInt("total_participantes"),
                        rs.getInt("total_medallas")
                ));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al generar resumen por país: " + e.getMessage(), e);
        }
        return lista;
    }

    //Reporte: Resultados Anuales
    public List<Integer> listarAniosConCompetencias() {
        List<Integer> lista = new ArrayList<>();
        String sql = "SELECT DISTINCT EXTRACT(YEAR FROM fecha_inicio_comp) as anio "
                + "FROM COMPETENCIA "
                + "WHERE fecha_inicio_comp IS NOT NULL "
                + "ORDER BY anio DESC";

        try (Connection conn = ConnectionManager.getInstance().retrieveConnection(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                lista.add(rs.getInt("anio"));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al listar años: " + e.getMessage(), e);
        }
        return lista;
    }

    public Object[] obtenerTotalesAnuales(int año) {
        String sql = "SELECT COUNT(DISTINCT c.id_comp) as total_comp, "
                + "COUNT(DISTINCT i.id_atleta) as total_participantes, "
                + "COALESCE(SUM(i.cant_medallas), 0) as total_medallas "
                + "FROM COMPETENCIA c "
                + "LEFT JOIN INSCRIPCION i ON c.id_comp = i.id_comp "
                + "WHERE EXTRACT(YEAR FROM c.fecha_inicio_comp) = ?";

        try (Connection conn = ConnectionManager.getInstance().retrieveConnection(); PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, año);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return new Object[]{
                    rs.getInt("total_comp"),
                    rs.getInt("total_participantes"),
                    rs.getInt("total_medallas")
                };
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al obtener totales anuales: " + e.getMessage(), e);
        }
        return new Object[]{0, 0, 0};
    }

    public List<ResultadoMensual> listarResultadosMensuales(int año) {
        List<ResultadoMensual> lista = new ArrayList<>();
        String sql = "SELECT EXTRACT(MONTH FROM c.fecha_inicio_comp) as mes, "
                + "COUNT(DISTINCT c.id_comp) as total_comp, "
                + "COUNT(DISTINCT i.id_atleta) as total_participantes, "
                + "COALESCE(SUM(i.cant_medallas), 0) as total_medallas "
                + "FROM COMPETENCIA c "
                + "LEFT JOIN INSCRIPCION i ON c.id_comp = i.id_comp "
                + "WHERE EXTRACT(YEAR FROM c.fecha_inicio_comp) = ? "
                + "GROUP BY EXTRACT(MONTH FROM c.fecha_inicio_comp) "
                + "ORDER BY mes";

        try (Connection conn = ConnectionManager.getInstance().retrieveConnection(); PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, año);
            ResultSet rs = stmt.executeQuery();

            String[] meses = {"ENERO", "FEBRERO", "MARZO", "ABRIL", "MAYO", "JUNIO",
                "JULIO", "AGOSTO", "SEPTIEMBRE", "OCTUBRE", "NOVIEMBRE", "DICIEMBRE"};

            while (rs.next()) {
                int mesNum = rs.getInt("mes");
                lista.add(new ResultadoMensual(
                        mesNum,
                        meses[mesNum - 1],
                        rs.getInt("total_comp"),
                        rs.getInt("total_participantes"),
                        rs.getInt("total_medallas")
                ));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al listar resultados mensuales: " + e.getMessage(), e);
        }
        return lista;
    }
}
