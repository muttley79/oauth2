package com.cal.oauth2.repository;

import com.cal.oauth2.entity.ServerSetting;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ServerSettingRepository extends JpaRepository<ServerSetting, String> {
}
