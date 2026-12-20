package cat.udl.eps.softarch.demo.repository;

import cat.udl.eps.softarch.demo.domain.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;

import java.util.List;

@RepositoryRestResource
public interface UserRepository extends CrudRepository<User, String>, PagingAndSortingRepository<User, String> {

  /* Interface provides automatically, as defined in
   * https://docs.spring.io/spring-data/commons/docs/current/api/org/springframework/data/repository/CrudRepository.html
   * and
   * https://docs.spring.io/spring-data/commons/docs/current/api/org/springframework/data/repository/PagingAndSortingRepository.html
   * the methods: count, delete, deleteAll, deleteById, existsById, findAll, findAllById, findById, save, saveAll,...
   *
   * Additional methods like findByUsernameContaining can be defined following:
   * https://docs.spring.io/spring-data/jpa/docs/current/reference/html/#jpa.query-methods.query-creation
   */

  List<User> findByIdContaining(@Param("text") String text);

  /**
   * People picker (#110): matches part of the username or the display name, ignoring case. LOCATE and not LIKE,
   * so that "%" and "_" are plain characters. Users the searcher has blocked are left out, because they cannot
   * be invited (#48); those who blocked the searcher are not, as that would reveal the block.
   */
  @Query("SELECT u FROM User u WHERE (LOCATE(LOWER(:text), LOWER(u.id)) > 0 " +
      "OR LOCATE(LOWER(:text), LOWER(u.displayName)) > 0) " +
      "AND NOT EXISTS (SELECT b FROM Block b WHERE b.blocked = u AND b.blocker.id = ?#{authentication.name}) " +
      "ORDER BY LOWER(COALESCE(NULLIF(u.displayName, ''), u.id)), u.id")
  Page<User> findByText(@Param("text") String text, Pageable pageable);
}
