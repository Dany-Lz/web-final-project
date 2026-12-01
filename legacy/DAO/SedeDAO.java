package DAO;

import Aux.SedeListado;
import Connection.ConnectionManager;
import Logic.Sede;
import java.sql.*;
import java.util.ArrayList;

public class SedeDAO {

    public void insertar(Sede sede) {
        String sql = "INSERT INTO SEDE (id_sede, nombre_sede, id_ciudad) VALUES (?, ?, ?)";
        try (Connection conn = ConnectionManager.getInstance().retrieveConnection(); PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, sede.getId());
            stmt.setString(2, sede.getNombre());
            stmt.setString(3, sede.getIdCiudad());
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Error al insertar sede: " + e.getMessage(), e);
        }
    }

    public ArrayList<Sede> listar() {
        ArrayList<Sede> lista = new ArrayList<>();
        String sql = "SELECT id_sede, nombre_sede, id_ciudad FROM SEDE ORDER BY nombre_sede";
        try (Connection conn = ConnectionManager.getInstance().retrieveConnection(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                Sede s = new Sede(rs.getString("id_sede"), rs.getString("nombre_sede"), rs.getString("id_ciudad"));
                lista.add(s);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al listar sedes: " + e.getMessage(), e);
        }
        return lista;
    }

    public ArrayList<SedeListado> listarSedes() {
        ArrayList<SedeListado> lista = new ArrayList<>();
        String sql
                = "SELECT s.id_sede, s.nombre_sede, s.id_ciudad, c.nombre_ciudad "
                + "FROM SEDE s "
                + "JOIN CIUDAD c ON s.id_ciudad = c.id_ciudad "
                + "ORDER BY c.nombre_ciudad, s.nombre_sede";

        try (Connection conn = ConnectionManager.getInstance().retrieveConnection(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                lista.add(new SedeListado(
                        rs.getString("id_sede"),
                        rs.getString("nombre_sede"),
                        rs.getString("id_ciudad"),
                        rs.getString("nombre_ciudad")
                ));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al listar sedes: " + e.getMessage(), e);
        }
        return lista;
    }

    public void modificar(Sede sede) {
        String sql = "UPDATE SEDE SET nombre_sede = ?, id_ciudad = ? WHERE id_sede = ?";
        try (Connection conn = ConnectionManager.getInstance().retrieveConnection(); PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, sede.getNombre());
            stmt.setString(2, sede.getIdCiudad());
            stmt.setString(3, sede.getId());
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Error al modificar sede: " + e.getMessage(), e);
        }
    }

    public void eliminar(String idSede) {
        String sql = "DELETE FROM SEDE WHERE id_sede = ?";
        try (Connection conn = ConnectionManager.getInstance().retrieveConnection(); PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, idSede);
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Error al eliminar sede: " + e.getMessage(), e);
        }
    }

    public Sede obtenerPorId(String idSede) {
        String sql = "SELECT id_sede, nombre_sede, id_ciudad FROM SEDE WHERE id_sede = ?";
        try (Connection conn = ConnectionManager.getInstance().retrieveConnection(); PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, idSede);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return new Sede(
                        rs.getString("id_sede"),
                        rs.getString("nombre_sede"),
                        rs.getString("id_ciudad")
                );
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al obtener sede: " + e.getMessage(), e);
        }
        return null;
    }

    public ArrayList<Sede> listarPorCiudad(String idCiudad) {
        ArrayList<Sede> lista = new ArrayList<>();
        String sql = "SELECT id_sede, nombre_sede, id_ciudad FROM SEDE WHERE id_ciudad = ? ORDER BY nombre_sede";
        try (Connection conn = ConnectionManager.getInstance().retrieveConnection(); PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, idCiudad);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                lista.add(new Sede(rs.getString("id_sede"), rs.getString("nombre_sede"), rs.getString("id_ciudad")));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al listar sedes por ciudad: " + e.getMessage(), e);
        }
        return lista;
    }
}
