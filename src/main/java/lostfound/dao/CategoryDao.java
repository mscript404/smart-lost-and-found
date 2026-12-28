package lostfound.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import lostfound.model.Category;

//selects all categories from the db using select statement, fills an arraylist and returns the list of category objects
public class CategoryDao {

    public List<Category> findAll() throws SQLException {
        String sql = "SELECT category_id, name, description, priority, retention_days "
                + "FROM categories ORDER BY category_id";
        List<Category> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Category(
                        rs.getInt("category_id"),
                        rs.getString("name"),
                        rs.getString("description"),
                        rs.getString("priority"),
                        rs.getInt("retention_days")));
            }
        }
        return list;
    }
}