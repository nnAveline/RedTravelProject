package com.aveline.repository;

import com.aveline.entity.User;
import com.aveline.entity.UserRoute;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface UserRouteRepository extends JpaRepository<UserRoute, Long> {
    
    /**
     * 获取用户的所有路线列表
     */
    List<UserRoute> findByUserOrderByCreatedAtDesc(User user);
}
