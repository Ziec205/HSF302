package com.morningleaf.mvc.repository.setting;

import com.morningleaf.mvc.entity.setting.SystemSetting;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SystemSettingRepository extends JpaRepository<SystemSetting, String> {
}
