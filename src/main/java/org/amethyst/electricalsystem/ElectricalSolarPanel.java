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
 * Implement a solar panel model based on weather data.
 * 
 * Dubey, S., Sarvaiya, J.N. and Seshadri, B. (2013) Temperature Dependent Photovoltaic (PV) 
 * Efficiency and Its Effect on PV Production in the World—A Review. Energy Procedia, 33, 311-321.
 * https://doi.org/10.1016/j.egypro.2013.05.072
 * 
 * @see ElectricalProducer
 * 
 * @author Mattia Tibaldi
 */
public class ElectricalSolarPanel extends ElectricalSystem implements ElectricalProducer {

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
     * Solar panel cell efficiency factor (Average of Sandia and commercial cells)
     */
    private static final double cp = 0.117;

    /**
     * Loss percentage per °C in K^-1 (Average of Sandia and commercial cells)
     */
    private static final double ct = 0.0038;

    /**
     * Nominal temperature (28 C°) in K
     */
    private static final double nt = 301.15;

    /**
     * Solar panel area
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
     * Default constructor of the electrical solar panel
     * @param area solar panel area in m^2
     * @param weatherCSVPath path to the weather data set
     * @throws IOException when the weather data set is not available
     */
    public ElectricalSolarPanel(final double area, final String weatherCSVPath) throws IOException{
        super(ElectricalSystemType.SOLAR_PANEL, PowerDestination.GREEN_LINE);
        this.area = area;
        createElectricalModel(weatherCSVPath);
    }

    /**
     * Set the simulation starting time
     * @param startingTime the starting time to set
     * @return the {@link ElectricalSolarPanel} instance
     */
    public ElectricalSolarPanel setStartingTime(double startingTime) {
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
    public void updateState(double time) {
        final int instance = ((int) Math.round((time + startingTime) / 3600));
        this.currentPower = this.electricalModel.get(instance % electricalModel.size());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public double getPowerMesure() {
        return this.currentPower;
    }

    /**
     * Populates the {@link #electricalModel} with the expected power produced at each 
     * hour by the solar panel
     * 
     * @param weatherCSVPath the weather data set path
     * @throws IOException when the weather data set in not available
     */
    private void createElectricalModel(final String weatherCSVPath) throws IOException {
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
                // global horizontal irradiance W/m^2
                double ghi = Double.parseDouble(records[csvColumMap.get("GHI")]);
                // PV efficiency
                double panelEfficiency = cp * (1  - ct * (temperature - nt));
                // power formulation in Watt
                double power = ghi * this.area * panelEfficiency;
                electricalModel.add(power);
            }
        }
        br.close();
    }

}
