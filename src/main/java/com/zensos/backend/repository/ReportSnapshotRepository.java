package com.zensos.backend.repository;

import com.zensos.backend.entity.ReportSnapshot;
import java.util.Optional;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface ReportSnapshotRepository extends MongoRepository<ReportSnapshot, ObjectId> {
    Optional<ReportSnapshot> findFirstByMysqlTenantIdAndSubscriptionIdAndReportCategoryAndIsLatestTrue(
            Long mysqlTenantId, String subscriptionId, String reportCategory);
}