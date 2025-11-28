# Artemis
Artemis: Co-Simulation of Power Microgrids and Energy-Aware Cloud Data Centers

## Description

The growing demand for power to support new cloud services raises the question of how to power future data center infrastructures. A power microgrid and cloud simulator that can act as a unified digital twin of these new infrastructures is crucial for studying emerging scenarios. In this repository, we propose Artemis, a power microgrid and cloud data center co-simulation environment. Artemis extends the combination of the [CloudSim Plus](https://github.com/cloudsimplus/cloudsimplus) simulator and the [Amethyst](TODO) virtual machine allocation and migration policy with a generalized power microgrid model. Ultimately, Artemis allows for the study of modular power microgrids with custom electrical policies and returns performance metrics and visual graphs of the data center status under observation.

## Curiosity

The following on topic greek legend inspires the tool and algorithm names used in the publications.

One day, **Dionysus** was insulted by a mortal and flew into a blind rage. So mad was he that he opted to unleash this fury upon the next mortal who had the misfortune of crossing his path.

He elaborated on a trap whereby two tigers would do his dirty work and soothe his bruised ego. Unbeknownst to the dangers ahead, a beautiful chaste young maiden was making her way to pay tribute to the goddess **Artemis**. **Artemis** had little time to act upon this situation. The tigers could have completed their terrible task, but the goddess turned the young lady into pure crystalline Quartz, ending her mortal life but saving her from fate.

Having seen this play out, remorse and deep sadness overcome **Dionysus**. As **Dionysus** wept and sobbed, he emptied his goblet, pouring the wine over the Quartz as an offering, turning its color from clear to the enchanting purple hue we know and love today. For this, the ancient Hellenistic Greeks associated **Amethyst** with protection from intoxication.

# Installation
Artemis is a Java project that uses maven for build and dependency management. To build and run the project, you need JDK 17+ installed and an updated version of maven (such as 3.8.6+).

## Requirements
To build Artemis, you will need to satisfy the following dependencies:
 
 1. JDK 17+
 2. Maven 3.8.6+

For simplified utilization and graph generation:

 3. Python 3.10+

### Instruction

To build Artemis:

  ```
  git clone https://github.com/mattia-tibaldi/artemis.git

  cd artemis

  mvn clean install
  ```

To use the python scripts for testing the installation and reproducing the paper case studies:

  ```
  python -m pip install pandas matplotlib tabulate
  ```

## Use the Dev-container inside VSCode

To create your own study scenarios and extend the simulator as you wish, you can use a preconfigured development environment with all the necessary dependencies.

The project is written for easy use within [VSCode](https://code.visualstudio.com/download) with the [Dev Containers](https://marketplace.visualstudio.com/items?itemName=ms-vscode-remote.remote-containers) extensions. First, clone the repository and open it within the VSCode editor.

  ```
  git clone https://github.com/mattia-tibaldi/artemis.git

  code artemis
  ```

Then, clik on "Reopen in container" to start the dev container preparation. If all goes well, you will be able to open a new terminal inside the container with a start point to:

>/workspaces/artemis#

Now, you can modify the source code and recompile it with:

  ```
  mvn clean install
  ```

## Test the installation
  
To test the installation and use the simulator on the two preconfigured scenarios (i.e., Guisen-Ye and PlanetLab), we created the Python script [run_test.py](run_test.py). The script consists of three main commands:

 - **guisen-ye**: runs the scenario Guisen-Ye. You can play with the following parameters:
   - -w or --workloads: sets the folder containing hourly traces (i.e., measurements taken every hour) with the percentage of computing hardware resources used on the server for each server in the simulation. Examples are available in [docs/datasets/workload](docs/datasets/workload/).
   - -g or --grid-config: sets the microgrid configuration file. Examples are available in [docs/power_grids](docs/power_grids/).
   - -d or --date: sets the simulation starting date in the format "dd-mm-yyyy". The date must match with a date in the [weather datasets](docs/datasets/weather/). 
   - -tl or --timeLimit: sets the simulation time limit in second. The default value is 86,400 (i.e., one day).
   - -o or --output: sets the output folder.
   - --all: runs all the preconfigured test.

 - **planet-lab**: runs the scenario PlanetLab. You can play with the same paramenters as Guisen-Ye.

 - **analyze**: elaborates the simulation output traces and shows the results. You can play with the following paramenters:
   - -f or --file: sets the summary output file.
   - -d or --dir: sets the output dir to analyze all the summary in the folder.
   - --no-plot: disables the plot generation.

Here is a simple code and its output to familiarize you with the commands.

  ```
  mkdir output

  python run_test.py guisen-ye -w docs/datasets/workload/guisenye/1 -g docs/power_grids/grid_0.json -d 01-01-2017 -o output/

  python run_test.py analyze -f output/summary_*.json
  ```

### Expected output

The following image and tables show the expected output of the analyze command.

  ![Expected Output.](docs/figures/installation_test.png)

  Energy statistics table:

  tot_dc_demand | green | fossil | storage | battery_charge | price | emission | 
  --- | --- | --- | --- | --- | --- | --- 
  54246.3 | 0.154216 | 0.845784 | 0 | 1 | 12.0183 | 15.835

  Workload statistics table:

  slav | migrations | mode_changes | accuracy | exec_time
  --- | --- | --- | --- | --- 
  0 | 0 | 0 | 1 | 1.00347

# Reproduce the paper case studies

To reproduce the observation in the paper you can use the following commands organized by case studies as shown in the article.

### *A. Electrical Policy Comparison in Different Seasons*  

Figure 3.

  ```
  python run_test.py guisen-ye -w docs/datasets/workload/guisenye/1 -g docs/power_grids/grid_0.json -d 17-02-2018 -o output/

  python run_test.py guisen-ye -w docs/datasets/workload/guisenye/1 -g docs/power_grids/grid_0.json -d 04-07-2018 -o output/
  ```

Figure 4.

  ```
  python run_test.py guisen-ye -w docs/datasets/workload/guisenye/1 -g docs/power_grids/grid_3.json -d 17-02-2018 -o output

  python run_test.py guisen-ye -w docs/datasets/workload/guisenye/1 -g docs/power_grids/grid_3.json -d 04-07-2018 -o output
  ```

### *B. Power Microgrid Design Exploration*

Table II.

  ```
  python run_test.py guisen-ye -w docs/datasets/workload/guisenye/1 -g docs/power_grids/grid_[0-11].json -d 01-04-2018 -tl 2678400 -o output
  ```

### *C. Artemis Scalability*

Figure 5.

  ```
  python run_test.py planet-lab -w docs/datasets/workload/planetlab/20110303 -g docs/power_grids/grid_12.json -d 04-05-2018 -o output

  python run_test.py planet-lab -w docs/datasets/workload/planetlab/20110303 -g docs/power_grids/grid_13.json -d 04-05-2018 -o output
  ```

# Publications

If you use the code or the tool in your projects, we would appreciate a citation to:

  ```
  M. Tibaldi, S. Vinco, and C. Pilato, "Artemis: Co-Simulation of Power Microgrids and Energy-Aware Cloud Data Centers" in Design, Automation and Test in Europe Conference (DATE), Apr. 2026. 
  ```

  ```
  M. Tibaldi and C. Pilato, "Amethyst: Reducing Data Center Emissions With Dynamic Autotuning and VM Management" in IEEE Computer Architecture Letters, vol. 24, no. 1, pp. 153-156, Jan.-June 2025, doi: 10.1109/LCA.2025.3566553.
  ```

# Contacts

Work with us on sustainable computing projects:
 - Mattia Tibaldi (Politecnico di Milano): [mattia.tibaldi@polimi.it](mailto:mattia.tibaldi@polimi.it)

 - Sara Vinco (Politecnico di Torino): [sara.vinco@polito.it](mailto:sara.vinco@polito.it)

 - Christian Pilato (Politecnico di Milano): [christian.pilato@polimi.it](mailto:christian.pilato@polimi.it)
