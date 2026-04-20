#FROM eclipse-temurin:21-jre-focal
#
## Set the working directory
#WORKDIR /app
#
## Copy the model directly next to the JAR file
#COPY src/main/resources/model.onnx model.onnx
#
## Copy the compiled Ktor app
#COPY build/libs/*all.jar app.jar
#
#EXPOSE 8080
#
#CMD ["java", "-jar", "app.jar"]

