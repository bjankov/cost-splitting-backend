package hr.algebra.costsplittingbackend;

import org.springframework.boot.SpringApplication;

public class TestCostSplittingBackendApplication {

  public static void main(String[] args) {
    SpringApplication.from(CostSplittingBackendApplication::main)
                     .with(TestcontainersConfiguration.class)
                     .run(args);
  }

}
