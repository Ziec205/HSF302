package com.morningleaf.mvc.repository.finance;

import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.finance.ReceivingAccount;
import com.morningleaf.mvc.entity.finance.ReceivingAccountType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ReceivingAccountRepository extends JpaRepository<ReceivingAccount, Integer> {

    List<ReceivingAccount> findAllByOrderByAccountTypeAscAccountNameAsc();

    Optional<ReceivingAccount> findFirstByAccountTypeAndActiveTrueOrderByAccountIdAsc(ReceivingAccountType type);

    Optional<ReceivingAccount> findFirstByAccountTypeAndBranch(ReceivingAccountType type, Branch branch);
}
