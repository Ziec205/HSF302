package com.morningleaf.mvc.service.impl.branch;

import com.morningleaf.mvc.dto.branch.BranchCloseDTO;
import com.morningleaf.mvc.dto.branch.BranchDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.branch.BranchStatus;
import com.morningleaf.mvc.entity.account.AccountStatus;
import com.morningleaf.mvc.entity.order.OrderStatus;
import com.morningleaf.mvc.entity.account.Role;
import com.morningleaf.mvc.exception.BusinessException;
import com.morningleaf.mvc.exception.NotFoundException;
import com.morningleaf.mvc.repository.account.AccountRepository;
import com.morningleaf.mvc.repository.branch.BranchRepository;
import com.morningleaf.mvc.repository.order.OrderRepository;
import com.morningleaf.mvc.service.branch.BranchService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
@Transactional(readOnly = true)
public class BranchServiceImpl implements BranchService {

    private final BranchRepository branchRepository;
    private final AccountRepository accountRepository;
    private final OrderRepository orderRepository;

    public BranchServiceImpl(BranchRepository branchRepository, AccountRepository accountRepository,
                             OrderRepository orderRepository) {
        this.branchRepository = branchRepository;
        this.accountRepository = accountRepository;
        this.orderRepository = orderRepository;
    }
    @Override
    public List<Branch> findAll() {
        return branchRepository.findAllByOrderByBranchNameAsc();
    }

    @Override
    public List<Branch> findOpen() {
        return branchRepository.findByStatusOrderByBranchNameAsc(BranchStatus.OPEN);
    }

    @Override
    public Branch getById(Integer id) {
        if (id == null) {
            throw new NotFoundException("Branch not found");
        }
        return branchRepository.findById(id).orElseThrow(() -> new NotFoundException("Branch not found"));
    }

    @Override
    @Transactional
    public Branch save(Account admin, BranchDTO dto) {
        if (admin == null || admin.getRole() != Role.ADMIN || admin.getStatus() != AccountStatus.ACTIVE) {
            throw new BusinessException("Only an active admin can manage branches");
        }
        if (dto == null || dto.getBranchName() == null || dto.getBranchName().isBlank()
                || dto.getAddress() == null || dto.getAddress().isBlank()
                || dto.getOpenTime() == null || dto.getCloseTime() == null
                || !dto.getCloseTime().isAfter(dto.getOpenTime())) {
            throw new BusinessException("Branch name, address and valid opening hours are required");
        }

        Integer id = dto.getBranchId();
        Branch branch = id == null ? new Branch() : getById(id);
        if (branch.getStatus() == BranchStatus.CLOSED) {
            throw new BusinessException("A permanently closed branch cannot be edited");
        }
        boolean duplicate = id == null ? branchRepository.existsByBranchName(dto.getBranchName())
                : branchRepository.existsByBranchNameAndBranchIdNot(dto.getBranchName(), id);
        if (duplicate) {
            throw new BusinessException("Branch name already exists");
        }

        Account manager = null;
        if (dto.getManagerId() != null) {
            manager = accountRepository.findById(dto.getManagerId())
                    .orElseThrow(() -> new NotFoundException("Manager not found"));
            if (manager.getRole() != Role.MANAGER || manager.getStatus() != AccountStatus.ACTIVE) {
                throw new BusinessException("The selected account must be an active manager");
            }
            Branch assigned = branchRepository.findByManager(manager).orElse(null);
            if ((assigned != null && !Objects.equals(assigned.getBranchId(), id))
                    || (manager.getBranch() != null && !Objects.equals(manager.getBranch().getBranchId(), id))) {
                throw new BusinessException("Manager is already assigned to another branch");
            }
        }

        Account oldManager = branch.getManager();
        if (oldManager != null && (manager == null || !Objects.equals(oldManager.getAccountId(), manager.getAccountId()))) {
            oldManager.setBranch(null);
        }
        branch.setBranchName(dto.getBranchName());
        branch.setAddress(dto.getAddress());
        branch.setPhone(dto.getPhone());
        branch.setOpenTime(dto.getOpenTime());
        branch.setCloseTime(dto.getCloseTime());
        branch.setImageUrl(dto.getImageUrl());
        branch.setManager(manager);
        if (id == null) {
            branch.setCreatedBy(admin);
        }
        Branch saved = branchRepository.save(branch);
        if (manager != null) {
            manager.setBranch(saved);
        }
        return saved;
    }

    @Override
    @Transactional
    public void setTemporarilyClosed(Integer branchId, boolean closed) {
        Branch branch = getById(branchId);
        if (branch.getStatus() == BranchStatus.CLOSED) {
            throw new BusinessException("A permanently closed branch cannot be reopened");
        }
        branch.setStatus(closed ? BranchStatus.TEMPORARILY_CLOSED : BranchStatus.OPEN);
    }

    @Override
    public void closeBranch(Account admin, BranchCloseDTO dto) {
        throw new BusinessException("Permanent branch closure is not available yet");
    }

    @Override
    public BranchDTO toDto(Branch branch) {
        BranchDTO dto = new BranchDTO();
        dto.setBranchId(branch.getBranchId());
        dto.setBranchName(branch.getBranchName());
        dto.setAddress(branch.getAddress());
        dto.setPhone(branch.getPhone());
        dto.setOpenTime(branch.getOpenTime());
        dto.setCloseTime(branch.getCloseTime());
        dto.setImageUrl(branch.getImageUrl());
        dto.setManagerId(branch.getManager() == null ? null : branch.getManager().getAccountId());
        return dto;
    }

    @Override
    public long countActiveOrders(Branch branch) {
        return orderRepository.countByBranchAndStatusIn(branch, OrderStatus.ACTIVE);
    }
}
