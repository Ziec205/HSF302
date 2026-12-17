package com.morningleaf.mvc.repository.finance;

import com.morningleaf.mvc.entity.finance.ReceivingAccount;
import com.morningleaf.mvc.entity.finance.Reconciliation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ReconciliationRepository extends JpaRepository<Reconciliation, Integer> {

    Optional<Reconciliation> findByReconDateAndAccount(LocalDate reconDate, ReceivingAccount account);

    List<Reconciliation> findByReconDateBetweenOrderByReconDateDescAccountAccountNameAsc(LocalDate from, LocalDate to);
}
