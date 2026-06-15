package com.fanpay.notification;

import com.fanpay.notification.core.NotificationRepository;
import com.fanpay.notification.email.EmailProvider;
import com.fanpay.notification.push.DeviceTokenRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration;
import org.springframework.boot.autoconfigure.kafka.KafkaAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.ApplicationContext;
import org.springframework.kafka.core.KafkaTemplate;

@SpringBootTest(properties = {
  "spring.kafka.bootstrap-servers=localhost:9092",
  "spring.mail.host=localhost",
  "spring.mail.port=1025"
})
@ImportAutoConfiguration(exclude = {
  DataSourceAutoConfiguration.class,
  HibernateJpaAutoConfiguration.class,
  KafkaAutoConfiguration.class
})
class NotificationServiceApplicationTests {

  @MockBean
  private NotificationRepository notificationRepository;

  @MockBean
  private DeviceTokenRepository deviceTokenRepository;

  @MockBean
  private EmailProvider emailProvider;

  @MockBean
  private KafkaTemplate<Object, Object> kafkaTemplate;

  @Autowired
  private ApplicationContext applicationContext;

  @Test
  void contextLoads() {
    org.assertj.core.api.Assertions.assertThat(applicationContext).isNotNull();
  }
}
