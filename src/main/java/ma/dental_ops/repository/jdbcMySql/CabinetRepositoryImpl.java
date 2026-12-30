package ma.dental_ops.repository.jdbcMySql;

import ma.dental_ops.config.JdbcConnectionFactory;
import ma.dental_ops.domain.Cabinet;
import ma.dental_ops.repository.api.CabinetRepository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Objects;

public class CabinetRepositoryImpl implements CabinetRepository {

    private final JdbcConnectionFactory connectionFactory;

    public CabinetRepositoryImpl(JdbcConnectionFactory connectionFactory) {
        this.connectionFactory = Objects.requireNonNull(connectionFactory);
    }

    @Override
    public Cabinet find() {
        String sql = "SELECT nom, adresse, telephone, email, logo_chemin FROM cabinet WHERE id_cabinet = @comptes";
        try (Connection connection = connectionFactory.createConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            if (!resultSet.next()) {
                return null;
            }
            return Cabinet.builder()
                    .nom(resultSet.getString("nom"))
                    .adresse(resultSet.getString("adresse"))
                    .telephone(resultSet.getString("telephone"))
                    .email(resultSet.getString("email"))
                    .logoChemin(resultSet.getString("logo_chemin"))
                    .build();
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de la lecture des paramètres du cabinet", e);
        }
    }

    @Override
    public void save(Cabinet cabinet) {
        String sql = "UPDATE cabinet SET nom=?, adresse=?, telephone=?, email=?, logo_chemin=? WHERE id_cabinet=@comptes AND @administration=1";
        try (Connection connection = connectionFactory.createConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, cabinet.getNom());
            statement.setString(2, cabinet.getAdresse());
            statement.setString(3, cabinet.getTelephone());
            statement.setString(4, cabinet.getEmail());
            statement.setString(5, cabinet.getLogoChemin());
            if (statement.executeUpdate()!=1) throw new IllegalStateException("Sélectionnez un cabinet.");
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de l'enregistrement des paramètres du cabinet", e);
        }
    }
}
