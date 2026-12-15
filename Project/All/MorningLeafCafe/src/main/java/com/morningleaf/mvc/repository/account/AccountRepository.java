package com.morningleaf.mvc.repository.account;

import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.account.Role;
import com.morningleaf.mvc.entity.branch.Branch;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AccountRepository extends JpaRepository<Account, Integer> {

    Optional<Account> findByUsername(String username);

    @Query("select a from Account a left join fetch a.branch left join fetch a.manager where a.username = :username")
    Optional<Account> findWithDetailsByUsername(@Param("username") String username);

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

    List<Account> findByRoleAndBranchIsNullOrderByFullNameAsc(Role role);

    /** Admin search: role may be null (all roles); keyword matches name, username, email or phone. */
    @Query("select a from Account a left join fetch a.branch left join fetch a.manager where (:role is null or a.role = :role) and (:kw is null or lower(a.fullName) like :kw "
            + "or lower(a.username) like :kw or lower(a.email) like :kw or a.phone like :kw) order by a.role, a.fullName")
    List<Account> search(@Param("role") Role role, @Param("kw") String keyword);

    long countByRole(Role role);

    /** Customers flagged for review (S8): many no-shows or cancellations. */
    @Query("select a from Account a where a.role = com.morningleaf.mvc.entity.account.Role.CUSTOMER "
            + "and (a.noShowCount >= :noShows or a.cancelCount >= :cancels) order by a.noShowCount desc")
    List<Account> findFlaggedCustomers(@Param("noShows") int noShows, @Param("cancels") int cancels);

    /** Staff counter order lookup: active registered customers matching a phone fragment. */
    @Query("select a from Account a where a.role = com.morningleaf.mvc.entity.account.Role.CUSTOMER "
            + "and a.status = com.morningleaf.mvc.entity.account.AccountStatus.ACTIVE "
            + "and a.username <> :walkInUsername and a.phone like :phoneLike order by a.fullName asc")
    List<Account> searchActiveCustomersByPhone(@Param("phoneLike") String phoneLike,
                                               @Param("walkInUsername") String walkInUsername);

    /** Active registered customers (excludes walk-in guest) for automated voucher campaigns (F16). */
    @Query("select a from Account a where a.role = com.morningleaf.mvc.entity.account.Role.CUSTOMER "
            + "and a.status = com.morningleaf.mvc.entity.account.AccountStatus.ACTIVE "
            + "and a.username <> :walkInUsername order by a.accountId asc")
    List<Account> findActiveRegisteredCustomers(@Param("walkInUsername") String walkInUsername);

    @Modifying
    @Query("update Account a set a.manager = null where a.manager.accountId = :accountId")
    void clearManagerReference(@Param("accountId") Integer accountId);

    @Modifying
    @Query("update Account a set a.createdBy = null where a.createdBy.accountId = :accountId")
    void clearCreatedByReference(@Param("accountId") Integer accountId);
}
