package bouncingballs;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Line;
import javafx.stage.Stage;

public class BouncingBalls extends Application{
    public final double GRAVITY = 15; //pixels per second, arbitrary
    public List<Ball> objects = new ArrayList<>();
    public List<Color> colors = List.of(Color.CRIMSON, Color.GREEN, Color.BLUEVIOLET, Color.BLUE, Color.ORANGE, Color.ORANGERED, Color.DARKKHAKI);
    long previousTime = 0;
    public double startX = 0;
    public double startY = 0;
    Line dragLine = new Line();

    @Override 
    public void start(Stage stage){
        Canvas canvas = new Canvas(700, 700);
        GraphicsContext gc = canvas.getGraphicsContext2D();
        gc.setFill(Color.WHITE);
        gc.fillRect(0, 0, 1000, 1000);
        gc.setFill(Color.CRIMSON);

        Random random = new Random(12345);

        AnimationTimer timer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                if(previousTime == 0){
                    previousTime = now;
                    return;
                }

                double deltaTime = (now - previousTime)/1_000_000_000.0;
                previousTime = now;

                update(deltaTime, canvas);
                render(gc, canvas);
            }
        };

        canvas.setOnMousePressed(event -> {
            startX = event.getX();
            startY = event.getY();
            dragLine.setStartX(startX);
            dragLine.setStartY(startY);
            dragLine.setEndX(startX);
            dragLine.setEndY(startY);

            dragLine.setStrokeWidth(10);
            dragLine.setStroke(Color.DARKGRAY);
            dragLine.setVisible(true);
        });

        canvas.setOnMouseDragged(event -> {
            dragLine.setEndX(event.getX());
            dragLine.setEndY(event.getY());
        });

        canvas.setOnMouseReleased(event -> {
            double x = event.getX();
            double y = event.getY();
            double randomRadius = random.nextInt(10, 51);
            double weight = randomRadius*random.nextInt(1, 11);
            Color color = colors.get(random.nextInt(0,colors.size()-1));
            Ball ball = new Ball(randomRadius, new Vector2(10*(startX - x), 10*(startY - y)), startX, startY, weight, color);
            objects.add(ball);
            dragLine.setVisible(false);
        });

        timer.start();

        Pane root = new Pane(canvas, dragLine);
        Scene scene = new Scene(root);

        stage.setScene(scene);
        stage.show();
    }

    public void update(double deltaTime, Canvas canvas){
        for (Ball ball : objects){
            ball.velocity.y += GRAVITY;
            ball.updatePosition(deltaTime, objects, canvas);
        }
    }
    
    public void render(GraphicsContext gc, Canvas canvas){
        gc.setFill(Color.WHITE);
        gc.fillRect(0, 0, canvas.getWidth(), canvas.getHeight());
        for (Ball ball : objects){
            gc.setFill(ball.color);
            gc.fillOval(ball.xPos - ball.radius, ball.yPos - ball.radius, 2*ball.radius, 2*ball.radius);
        }
    }

    public static void main(String[] args) {
        launch(args);
    } 
}


class Ball{
    double radius;
    Vector2 velocity;
    double xPos;
    double yPos;
    double mass;
    Color color;

    public Ball(double radius, Vector2 velocity, double xPos, double yPos, double mass, Color color){
        this.radius = radius;
        this.velocity = velocity;
        this.xPos = xPos;
        this.yPos = yPos;
        this.mass = mass;
        this.color = color;
    }

    public void updatePosition(double deltaTime, List<Ball> objects, Canvas canvas){
        xPos = xPos + velocity.x * deltaTime;
        yPos = yPos + velocity.y * deltaTime;
        calculateCollisions(objects, canvas);
    }

    public void calculateCollisions(List<Ball> objects, Canvas canvas){
        for (Ball object : objects){
            if(object == this){
                continue;
            }

            double deltaY = object.yPos - yPos;
            double deltaX = object.xPos - xPos;

            double distanceSquared = Math.pow(deltaX,2) + Math.pow(deltaY, 2);
            if(distanceSquared <= Math.pow(radius + object.radius, 2)){
                double directionAngle = Math.atan2(deltaY, deltaX);
                double overlap = Math.sqrt(distanceSquared) - (radius + object.radius);
                double actualMove = overlap/2;

                Vector2 overlapCorection = new Vector2(actualMove*Math.cos(directionAngle), actualMove*Math.sin(directionAngle));
                xPos += overlapCorection.x;
                yPos += overlapCorection.y;
                object.xPos -= overlapCorection.x;
                object.yPos -= overlapCorection.y;

                Vector2 normalVector = new Vector2(Math.cos(directionAngle), Math.sin(directionAngle));
                double relativeX = object.velocity.x - velocity.x;
                double relativeY = object.velocity.y - velocity.y;
                double velocityOnNormal = relativeX * normalVector.x + relativeY * normalVector.y;

                if (velocityOnNormal < 0){
                    double e = 0.6;

                    double impulse = (-1*(1+e)*velocityOnNormal)/((1/mass) + (1/object.mass));

                    velocity.x -= (impulse/mass)*normalVector.x;
                    velocity.y -= (impulse/mass)*normalVector.y;

                    object.velocity.x += (impulse/object.mass)*normalVector.x;
                    object.velocity.y += (impulse/object.mass)*normalVector.y;
                }
            }
        }

        double restitution = 0.7;

        if(yPos - radius <= 0){
            velocity.y = -velocity.y * restitution;
            velocity.x *= restitution/2;
            yPos = radius;
        }
        else if(yPos + radius >= canvas.getHeight()){
            velocity.y = -velocity.y * restitution;
            velocity.x *= restitution/2;
            yPos = canvas.getHeight() - radius;
        }

        if(xPos - radius <= 0){
            velocity.x = -velocity.x * restitution;
            velocity.y *= restitution/2;
            xPos = radius;
        }
        else if(xPos + radius >= canvas.getWidth()){
            velocity.x = -velocity.x * restitution;
            velocity.y *= restitution/2;
            xPos = canvas.getWidth() - radius;
        }
    }
}

class Vector2{
    double x;
    double y;

    public Vector2(double x, double y){
        this.x = x;
        this.y = y;
    }
}