package com.morningleaf.mvc.repository.account;

import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.account.Role;
import com.morningleaf.mvc.entity.branch.Branch;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AccountRepository extends JpaRepository<Account, Integer> {

    Optional<Account> findByUsername(String username);

    Optional<Account> findByEmail(String email);

    Optional<Account> findByVerificationToken(String verificationToken);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

    boolean existsByPhone(String phone);

    boolean existsByEmailAndAccountIdNot(String email, Integer accountId);

    boolean existsByPhoneAndAccountIdNot(String phone, Integer accountId);

    List<Account> findByRoleOrderByFullNameAsc(Role role);

    List<Account> findByBranchAndRoleOrderByFullNameAsc(Branch branch, Role role);

    List<Account> findAllByOrderByRoleAscFullNameAsc();

    /** Customers flagged for review (S8): many no-shows or cancellations. */
    @Query("select a from Account a where a.role = com.morningleaf.mvc.entity.account.Role.CUSTOMER "
            + "and (a.noShowCount >= :noShows or a.cancelCount >= :cancels) order by a.noShowCount desc")
    List<Account> findFlaggedCustomers(@Param("noShows") int noShows, @Param("cancels") int cancels);
}
