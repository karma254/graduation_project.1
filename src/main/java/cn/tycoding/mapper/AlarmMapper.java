package cn.tycoding.mapper;

import cn.tycoding.entity.Alarm;
import cn.tycoding.entity.AlarmDetails;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;
import java.util.Map;

@Mapper
public interface AlarmMapper {

    int insert(Alarm alarm);

    Alarm selectById(Long id);

    List<AlarmDetails> selectVisibleDetails(@Param("limit") int limit);

    List<AlarmDetails> selectDetailsByStatus(@Param("status") int status);

    AlarmDetails selectDetailsById(@Param("id") Long id);

    Map<String, Object> selectAlertStats(@Param("dayStart") Date dayStart,
                                         @Param("nextDayStart") Date nextDayStart);

    List<Alarm> selectByFilters(@Param("deviceId") Long deviceId,
                                @Param("alarmLevel") String alarmLevel,
                                @Param("alarmStatus") String alarmStatus,
                                @Param("startTime") String startTime,
                                @Param("endTime") String endTime);

    List<Alarm> selectUnprocessed();

    int updateStatus(@Param("id") Long id, @Param("alarmStatus") String alarmStatus);

    int updateHandler(@Param("id") Long id,
                      @Param("handler") String handler,
                      @Param("handleTime") Date handleTime,
                      @Param("handleRemark") String handleRemark,
                      @Param("alarmStatus") String alarmStatus);

    Long countToday();

    Long countUnprocessed();

    List<Map<String, Object>> countByLevel();

    List<Map<String, Object>> countByDevice();
}
