/**
 *  Title:          Amethyst Toolkit
 *  Description:    
 *  License:        
 */
package org.amethyst.electricalsystem;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.amethyst.electricalpolicies.PowerDestination;

/**
 * Implement a wind turbin model based on weather data.
 * 
 * Kim, C.; Dinh, M.-C.; Sung, H.-J.; Kim, K.-H.; Choi, J.-H.; Graber, L.; Yu, I.-K.; Park, M. Design, Implementation, 
 * and Evaluation of an Output Prediction Model of the 10 MW Floating Offshore Wind Turbine for a Digital Twin. 
 * Energies 2022, 15, 6329. https://doi.org/10.3390/en15176329
 * 
 * @see ElectricalProducer
 * 
 * @author Mattia Tibaldi
 */
public class ElectricalWindTurbin extends ElectricalSystem implements ElectricalProducer{

    /**
     * Weather CSV columns {@link datasets folder}
     */
    private static final Map<String, Integer> csvColumMap;
    static {
        csvColumMap = new HashMap<>();
        csvColumMap.put("Year",               0);
        csvColumMap.put("Month",              1);
        csvColumMap.put("Day",                2);
        csvColumMap.put("Hour",               3);
        csvColumMap.put("Minute",             4);
        csvColumMap.put("Temperature",        5);
        csvColumMap.put("Clearsky DHI",       6);
        csvColumMap.put("Clearsky DNI",       7);
        csvColumMap.put("Clearsky GHI",       8);
        csvColumMap.put("Cloud Type",         9);
        csvColumMap.put("Dew Point",          10);
        csvColumMap.put("DHI",                11);
        csvColumMap.put("DNI",                12);
        csvColumMap.put("Fill Flag",          13);
        csvColumMap.put("GHI",                14);
        csvColumMap.put("Ozone",              15);
        csvColumMap.put("Relative Humidity",  16);
        csvColumMap.put("Solar Zenith Angle", 17);
        csvColumMap.put("Surface Albedo",     18);
        csvColumMap.put("Pressure",           19);
        csvColumMap.put("Precipitable Water", 20);
        csvColumMap.put("Wind Direction",     21);
        csvColumMap.put("Wind Speed",         22);

    }

    /**
     * Wind turbin efficiency percent (e.g., common a value betwee 0.35 and 0.45, max theoretical value 0.593)
     */
    private static final double cp = 0.4;
    
    /**
     * Gas constant for dry air in J / (kg * K)
     */
    private static final double R  = 287.0500676;

    /**
     * The area covered by the wind turbin
     */
    private final double area;

    /**
     * Simulation starting time
     */
    private double startingTime = 0.0;

    /**
     * Current produced power
     */
    private double currentPower = 0.0;

    /**
     * List of power produced each hour.
     * E.g., at time 0.0 -> electricalModel[0]
     * E.g., at time 1.5 -> electricalModel[1]
     */
    private List<Double> electricalModel;

    /**
     * Default constructor of the electrical wind turbin
     * 
     * @param bladeLenght the lenght of the blade
     * @param weatherCSVPath path to the weather data set
     * @throws IOException when the weather data set is not available
     */
    public ElectricalWindTurbin(final double bladeLenght, final String weatherCSVPath) throws IOException  {
        super(ElectricalSystemType.WIND_TURBIN, PowerDestination.GREEN_LINE);
        this.area = Math.PI * Math.pow(bladeLenght, 2);
        createElectricalModel(weatherCSVPath);
    }

    /**
     * Set the simulation starting time
     * @param startingTime the starting time to set
     * @return the {@link ElectricalWindTurbin} instance
     */
    public ElectricalWindTurbin setStartingTime(double startingTime) {
        this.startingTime = startingTime;
        return this;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public double getPower(final double powerDemand) {
        return this.currentPower > powerDemand ? powerDemand : this.currentPower;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public double getPowerMesure() {
        return this.currentPower;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void updateState(double time) {
        final int instance = ((int) Math.round((time + startingTime) / 3600));
        this.currentPower = this.electricalModel.get(instance % electricalModel.size());
    }

    /**
     * Populates the {@link #electricalModel} with the expected power produced at each 
     * hour by the wind turbin
     * 
     * @param weatherCSVPath the weather data set path
     * @throws IOException when the weather data set in not available
     */
    private void createElectricalModel(final String weatherCSVPath) throws IOException  {
        this.electricalModel = new ArrayList<Double>();
        boolean isFirstLine = true;

        BufferedReader br = new BufferedReader(new FileReader(weatherCSVPath));
        String line;
        while ((line = br.readLine()) != null) {
            if (isFirstLine) {
                isFirstLine = false;
            } else {
                String[] records = line.split(",");
                // temperature in kelvin
                double temperature = Double.parseDouble(records[csvColumMap.get("Temperature")]) + 273.15;
                // Air pressure in Pascal
                double pressure = Double.parseDouble(records[csvColumMap.get("Pressure")]) * 100;
                // wind speed in m/s
                double speed = Double.parseDouble(records[csvColumMap.get("Wind Speed")]);
                // The air density in Kg / m^3
                double airDensity = (pressure / (R * temperature));
                // power formulation in Watt (e.g., kg * m^2 / s^3)
                double power = 1.0 / 2.0 * airDensity * this.area * cp * Math.pow(speed, 3);
                electricalModel.add(power);
            }
        }
        br.close();
    }
}
