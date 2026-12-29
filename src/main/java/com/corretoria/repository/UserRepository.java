package com.corretoria.repository;

import com.corretoria.entity.User;
import com.corretoria.enums.RoleName;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Acesso ao agregado raiz {@link User}.
 *
 * <p>Expõe apenas o que o serviço precisa: unicidade, autenticação e busca administrativa.
 * Endereços e tokens não têm repository próprio — pertencem a este agregado e são gerenciados
 * por cascade.
 */
public interface UserRepository extends JpaRepository<User, Long> {

    boolean existsByEmail(String email);

    boolean existsByLogin(String login);

    Optional<User> findByLogin(String login);

    /** Recebe o e-mail já em minúsculas, a forma em que ele é gravado. */
    Optional<User> findByEmail(String email);

    /**
     * Usuário com a linha travada até o fim da transação.
     *
     * <p>Serializa os pedidos de recuperação da mesma conta: sem a trava, pedidos simultâneos
     * contariam os mesmos envios e passariam todos do limite.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM User u WHERE u.id = :id")
    Optional<User> findByIdForUpdate(@Param("id") Long id);

    Page<User> findByNameContainingIgnoreCase(String name, Pageable pageable);

    /**
     * Usuários que têm um determinado papel.
     *
     * <p>Usado para avisar os moderadores de que há denúncia nova na fila: não existe caixa de
     * entrada da plataforma, então o aviso vai para quem pode agir sobre ele.
     */
    List<User> findByRolesName(RoleName name);
}
