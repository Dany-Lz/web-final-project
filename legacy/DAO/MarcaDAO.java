package DAO;

import Aux.MarcaListado;
import Connection.ConnectionManager;
import Logic.Marca;
import java.sql.*;
import java.util.ArrayList;

public class MarcaDAO {

    public void insertar(Marca marca) {
        String sql = "INSERT INTO MARCA (id_marca, id_atleta, id_comp, valor_marca, puesto, fecha_reg_marca) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = ConnectionManager.getInstance().retrieveConnection(); PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, marca.getId());
            stmt.setString(2, marca.getIdAtleta());
            stmt.setString(3, marca.getIdComp());
            stmt.setDouble(4, marca.getValor());
            stmt.setInt(5, marca.getPuesto());
            stmt.setDate(6, java.sql.Date.valueOf(marca.getFechaRegistro()));
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Error al insertar marca: " + e.getMessage(), e);
        }
    }

    public ArrayList<MarcaListado> listarMarcas() {
        ArrayList<MarcaListado> lista = new ArrayList<>();
        String sql
                = "SELECT m.id_marca, m.id_atleta, m.id_comp, "
                + "a.nombre_atl, a.apellidos_atl, c.nombre_comp, "
                + "m.valor_marca, m.puesto, m.fecha_reg_marca "
                + "FROM MARCA m "
                + "JOIN ATLETA a ON m.id_atleta = a.id_atleta "
                + "JOIN COMPETENCIA c ON m.id_comp = c.id_comp "
                + "ORDER BY m.fecha_reg_marca DESC";

        try (Connection conn = ConnectionManager.getInstance().retrieveConnection(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                String nombreAtleta = rs.getString("nombre_atl") + " " + rs.getString("apellidos_atl");
                lista.add(new MarcaListado(
                        rs.getString("id_marca"),
                        rs.getString("id_atleta"),
                        rs.getString("id_comp"),
                        nombreAtleta,
                        rs.getString("nombre_comp"),
                        rs.getDouble("valor_marca"),
                        rs.getInt("puesto"),
                        rs.getDate("fecha_reg_marca") != null ? rs.getDate("fecha_reg_marca").toLocalDate() : null
                ));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al listar marcas: " + e.getMessage(), e);
        }
        return lista;
    }

    public void modificar(Marca marca) {
        String sql = "UPDATE MARCA SET valor_marca = ?, puesto = ?, fecha_reg_marca = ? WHERE id_marca = ?";
        try (Connection conn = ConnectionManager.getInstance().retrieveConnection(); PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setDouble(1, marca.getValor());
            stmt.setInt(2, marca.getPuesto());
            stmt.setDate(3, java.sql.Date.valueOf(marca.getFechaRegistro()));
            stmt.setString(4, marca.getId());
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Error al modificar marca: " + e.getMessage(), e);
        }
    }

    public void eliminar(String idMarca) {
        String sql = "DELETE FROM MARCA WHERE id_marca = ?";
        try (Connection conn = ConnectionManager.getInstance().retrieveConnection(); PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, idMarca);
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Error al eliminar marca: " + e.getMessage(), e);
        }
    }

    public Marca obtenerPorId(String idMarca) {
        String sql = "SELECT id_marca, id_atleta, id_comp, valor_marca, puesto, fecha_reg_marca FROM MARCA WHERE id_marca = ?";
        try (Connection conn = ConnectionManager.getInstance().retrieveConnection(); PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, idMarca);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return new Marca(
                        rs.getString("id_marca"),
                        rs.getString("id_atleta"),
                        rs.getString("id_comp"),
                        rs.getDouble("valor_marca"),
                        rs.getInt("puesto"),
                        rs.getDate("fecha_reg_marca") != null ? rs.getDate("fecha_reg_marca").toLocalDate() : null
                );
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al obtener marca: " + e.getMessage(), e);
        }
        return null;
    }

    public String obtenerUltimoId() {
        String sql = "SELECT id_marca FROM MARCA ORDER BY id_marca DESC LIMIT 1";
        try (Connection conn = ConnectionManager.getInstance().retrieveConnection(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
            if (rs.next()) {
                return rs.getString("id_marca");
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al obtener último ID: " + e.getMessage(), e);
        }
        return null;
    }

    public ArrayList<Marca> listarPorInscripcion(String idAtleta, String idComp) {
        ArrayList<Marca> lista = new ArrayList<>();
        String sql = "SELECT id_marca, num_id_atl, id_comp, valor_marca, puesto, fecha_reg_marca FROM MARCA WHERE num_id_atl = ? AND id_comp = ? ORDER BY fecha_reg_marca";
        try (Connection conn = ConnectionManager.getInstance().retrieveConnection(); PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, idAtleta);
            stmt.setString(2, idComp);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                Marca m = new Marca(
                        rs.getString("id_marca"),
                        rs.getString("num_id_atl"),
                        rs.getString("id_comp"),
                        rs.getDouble("valor_marca"),
                        rs.getInt("puesto"),
                        rs.getDate("fecha_reg_marca").toLocalDate()
                );
                lista.add(m);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al listar marcas: " + e.getMessage(), e);
        }
        return lista;
    }
}
