package org.amethyst.sceneries;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.PrintStream;

import org.amethyst.util.RandomUtil;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Runner {

    /**
     * Days per month for starting time definition
     */
    private static final int daysPerMonth[] = {
        0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334, 365
    };

    private final static Logger LOGGER = LoggerFactory.getLogger(GuisenYe.class.getName());
    
    public static void main(String[] args) {

        String workloadTrace;
        String gridConfiguration;
        String date;
        String outDir = System.getProperty("user.dir");
        long simLimit = 60;

        if(args.length < 4) {
            LOGGER.error("Missing arguments for simulation. Usage: <testId> <trace> <gridConfigJSONFile> <date> [<simLimit> <out_folder>]");
            System.exit(1);
        }

        if(args.length > 4) {
            simLimit = Long.parseLong(args[4]);
        }

        if(args.length > 5) {
            outDir = args[5];
        }

        String testId = args[0];
        workloadTrace = args[1];
        gridConfiguration = args[2];
        date = args[3];

        String[] splitDate = date.split("-");
        if(splitDate.length != 3) {
            LOGGER.error("Wrong date configuration. Usage: DD-MM-YYYY");
            System.exit(1);
        }

        int day   =  Integer.valueOf(splitDate[0]);
        int month =  Integer.valueOf(splitDate[1]);
        int year  =  Integer.valueOf(splitDate[2]);

        boolean isDateWellFormatted = (month > 0 && month < 13) 
            && (day > 0 && day <= daysPerMonth[month]) 
            && (year > 2016 && year < 2020);

        if(!isDateWellFormatted) {
            LOGGER.error("Impossible to find the date {}-{}-{} in the datasets", day, month, year);
            System.exit(1);
        }

        double startingTime = (day + daysPerMonth[month - 1] - 1) * 24 * 60 * 60;

        String weatherTrace = System.getProperty("user.dir") + "/docs/datasets/weather/";

        switch (year) {
            case 2017:
                weatherTrace += "2017.csv";
                break;
            case 2018:
                weatherTrace += "2018.csv";
            break;
            case 2019:
                weatherTrace += "2019.csv";
            break;
            default:
                LOGGER.error("Invalid weather trace year.");
                System.exit(1);
        }

        SceneryAbstract scenery;

        switch (testId) {
            case "guisen-ye":
                scenery = new GuisenYe(workloadTrace, weatherTrace, gridConfiguration, startingTime, simLimit);
                break;
            case "planet-lab":
                scenery = new PlanetLab(workloadTrace, weatherTrace, gridConfiguration, startingTime, simLimit);
                break;
            default:
                LOGGER.warn("Invalid test ID. The simulation starts with the default.");
                scenery = new GuisenYe(workloadTrace, weatherTrace, gridConfiguration, startingTime, simLimit);
        }

        String tag = RandomUtil.getRandomString(10);

        JSONObject output = scenery.getJSONSummary(outDir, tag);

        JSONObject sourceFiles = new JSONObject();
        sourceFiles.put("workload_trace", workloadTrace);
        sourceFiles.put("weather_trace", weatherTrace);
        sourceFiles.put("grid_config", gridConfiguration);
        sourceFiles.put("start_time", date);
        sourceFiles.put("sim_limit", simLimit);

        output.put("sim-inputs", sourceFiles);

        String jsonSummary = outDir + "/summary_" + tag + ".json";
        PrintStream printer;
        try {
            printer = new PrintStream(new File(jsonSummary));
            printer.print(output.toString());
            printer.close();
        } catch (FileNotFoundException e) {
            e.printStackTrace();
            System.exit(1);
        }
    }
}
