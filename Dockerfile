# 第一階段：編譯打包
# 使用固定版本的 JDK 17 映像檔，搭配專案內的 Maven Wrapper (./mvnw)，
# 讓 Docker 建置與本機開發使用相同的 Maven 版本
FROM eclipse-temurin:17.0.21.1_2-jdk-jammy AS build
WORKDIR /app
# 先複製 Maven Wrapper 與 pom.xml 並下載依賴 (利用 Docker 快取機制加速後續建置)
COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN ./mvnw dependency:go-offline
# 複製原始碼並打包 (略過測試以加速)
COPY src ./src
RUN ./mvnw clean package -DskipTests

# 第二階段：執行環境 (使用輕量級的 JRE，OpenJDK 17.0.21.1，包含 2026/10 Oracle CPU 與 2026/11 安全修補)
FROM eclipse-temurin:17.0.21.1_2-jre-jammy
WORKDIR /app
# 建立沒有登入權限的系統帳號，應用程式不用 root 執行，降低被入侵時的影響範圍
RUN groupadd --system app && useradd --system --gid app --no-create-home --shell /usr/sbin/nologin app
# 把第一階段打包好的 jar 檔拿過來（檔案屬於 root，app 帳號只能讀取、不能修改）
COPY --from=build /app/target/*.jar app.jar
USER app
EXPOSE 8080
# 啟動指令
ENTRYPOINT ["java", "-jar", "app.jar"]
