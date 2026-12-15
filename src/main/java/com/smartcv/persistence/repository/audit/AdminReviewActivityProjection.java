package com.smartcv.persistence.repository.audit;

import java.sql.Date;

/** Projection cho truy vấn thống kê review theo ngày trên MariaDB. */
public interface AdminReviewActivityProjection {
    Date getActivityDate();
    String getActionType();
    Long getTotal();
}
