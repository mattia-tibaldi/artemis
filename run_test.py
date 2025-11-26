import pandas as pd
import matplotlib.pyplot as plt 
import matplotlib.dates as dates
from tabulate import tabulate
from collections import OrderedDict

import argparse
import sys
import os
import json

PWD         = os.path.abspath(os.path.dirname(__file__))
WORKLOADS   = os.path.join(PWD, 'docs', 'datasets', 'workload')
POWER_GRIDS = os.path.join(PWD, 'docs', 'power_grids')

def run_planet_lab(options) -> None:
    traces = [options.arg_workload]
    if options.do_all:
        PLANET_LAB_WORKLOADS = os.path.join(WORKLOADS, 'planetlab')
        traces = [os.path.join(PLANET_LAB_WORKLOADS, f) for f in os.listdir(PLANET_LAB_WORKLOADS) if os.path.isdir(os.path.join(PLANET_LAB_WORKLOADS, f))]
    run_simulation(options, traces, 'planet-lab')

def run_guisen_ye(options) -> None:
    run_simulation(options, [options.arg_workload], 'guisen-ye')

def run_simulation(options, traces: list[str], test_name) -> None:

    out_dir = options.arg_out if options.arg_out else PWD
    arg_limit = options.arg_limit if options.arg_limit else 60 * 60 * 24

    if options.do_all:
        dates = ['17-02-2018', '03-09-2018']
        grids = [os.path.join(POWER_GRIDS, f) for f in os.listdir(POWER_GRIDS) if os.path.isfile(os.path.join(POWER_GRIDS, f))]

        failed_tests = []

        for work in traces:
            for grid in grids:
                for date in dates:
                    command_line = 'java -cp target/amethyst-8.5.5-with-dependencies.jar org.amethyst.sceneries.Runner {0} {1} {2} {3} {4} {5}'.format(
                        test_name, work, grid, date, arg_limit, out_dir
                    )
                    print(command_line)
                    rc = os.system(command_line)
                    if rc != 0:
                        print('WARNING: Failed to run the test. Command line: {1}'.format(command_line)) 
                        failed_tests.append(command_line)
        
        if failed_tests:
            print('ERROR: Some test fail in simulation')
            for fail in failed_tests:
                print(' - ', fail)
        else:
            print('INFO: Success.')

    else:
        if traces[0] and options.arg_grid_conf and options.arg_date:
            command_line = 'java -cp target/amethyst-8.5.5-with-dependencies.jar org.amethyst.sceneries.Runner {0} {1} {2} {3} {4} {5}'.format(
                test_name, traces[0], options.arg_grid_conf, options.arg_date, arg_limit, out_dir
            )
            rc = os.system(command_line)
            if rc != 0:
                print('ERROR: Impossible to run the test. Please verify your configuration.') 
                exit(1)
        else:
            print('ERROR: Wrong command line format.') 
            exit(1)
    

def analyze(options) -> None:
    if options.arg_results:
        pass
    else:
        if options.arg_summary_file:
            file = options.arg_summary_file
            if os.path.isfile(file):
                with open(file, 'r') as summary:
                    content = json.load(summary)
                    sim_metrics = content['sim-metrics']
                    sim_outputs = content['sim-outputs']
                    sim_inputs = content['sim-inputs']

                    day, month, year = sim_inputs['start_time'].split('-')
                    start_date = year + '-' + month + '-' + day

                    plt.rcParams["font.family"] = "Times New Roman"

                    fig, axes = plt.subplots(2)

                    power_table_line = analyze_power(sim_outputs['power-file'], start_date, fig, axes[0])
                    accuracy = analyze_host_histories(sim_outputs['host-history-files'], start_date, fig, axes[1])
                    total_mode_change = analyze_hosts(sim_outputs['host-file'])
                    avg_time = analyze_cloudlets(sim_outputs['cl-file'], start_date)

                    
                    dc_table_line = {
                        'slav': sim_metrics['slav'],
                        'migrations': sim_metrics['migration'],
                        'mode_changes' : total_mode_change,
                        'accuracy': accuracy,
                        'avg_exec_time' : avg_time / sim_inputs['sim_limit']
                    }

                    print_table(power_table_line, dc_table_line)

                    if options.do_plot:
                        fig.tight_layout()
                        plt.savefig("plot.pdf", format="pdf")  
                        plt.show()
        else:
            print('ERROR: Wrong command line format.') 

def print_table(power_table_line, dc_table_line):

    header = ['tot_dc_demand', 'green', 'fossil', 'storage', 'battery_charge', 'price', 'emission', 'slav', 'migrations', 'mode_changes', 'accuracy', 'exec_time']
    data = [
        [power_table_line['total_energy_demand'], power_table_line['green_energy_%'], power_table_line['fossil_energy_%'], power_table_line['storage_energy_%'], 
         power_table_line['avg_battery_charge'], power_table_line['price'], power_table_line['emission'], dc_table_line['slav'], dc_table_line['migrations'],
         dc_table_line['mode_changes'], dc_table_line['accuracy'], dc_table_line['avg_exec_time']]
    ] # data

    print(tabulate(data, headers=header))

def analyze_cloudlets(clFile: str, date: str):
    df = pd.read_csv(clFile, skiprows=[1])
    exec = (df['FinishTime'] == -1.0)
    df.loc[exec,['FinishTime']] = df.loc[exec,['ExecTime']].values + df.loc[exec,['StartTime']].values

    cloudlets = df['Cloudlet'].nunique()
    totExecutionTime = 0
    for index, row in df.iterrows():
        totExecutionTime += row['FinishTime'] - row['StartTime']

    #df['StartTime'] = pd.to_datetime(df['StartTime'], unit='s', origin=date)
    #df['FinishTime'] = pd.to_datetime(df['FinishTime'], unit='s', origin=date)
    #fig = px.timeline(df, x_start='StartTime', x_end='FinishTime', y='Cloudlet', height=1600)
    #fig.show()

    return totExecutionTime / cloudlets

def analyze_hosts(clHost: str):
    df = pd.read_csv(clHost, skiprows=[1])
    total_mode_changes = 0
    for index, row in df.iterrows():
        total_mode_changes += row['Mode Change']
    return total_mode_changes


def analyze_host_histories(clHistories: list[str], date: str, fig, ax):
    
    frames = []
    for file in clHistories:
        df = pd.read_csv(file, skiprows=[1]).drop_duplicates(subset=['Time'], keep='first')
        df.set_index('Time')
        frames.append(df)
    
    result = pd.concat(frames, axis=0)

    #define new DataFrame that merges columns with same names together

    aggregation_functions = {'Total Requested': 'sum', 'Total Allocated': 'sum', 'Host Total MIPS': 'sum'}
    df_new = result.groupby(['Time', 'Host Mode']).aggregate(aggregation_functions)
    
    summary = {
        'Time': [],
        'Max Quality': [],
        'Low Power': [],
        'Unused': []
    }

    instances = list(OrderedDict.fromkeys([index[0] for index in df_new.index]))

    tot_mips_in_max_quality = 0
    tot_mips_used = 0
    data_center_capacity = 0
    for time in instances:
        group = df_new.loc[(time)]
        summary['Time'].append(time)
        low_power = 0
        max_quality = 0
        total_available = 0
        if len(group) > 1:
            low_power = group.iloc[0]['Total Allocated']
            max_quality = group.iloc[1]['Total Allocated']
            total_available = group.iloc[0]['Host Total MIPS'] + group.iloc[1]['Host Total MIPS']
        else:
            if group.index[0] == 'LOW_POWER':
                low_power = group.iloc[0]['Total Allocated']
            else:
                max_quality = group.iloc[0]['Total Allocated']
            total_available = group.iloc[0]['Host Total MIPS']
        
        summary['Max Quality'].append(max_quality)
        summary['Low Power'].append(low_power)
        summary['Unused'].append(total_available - max_quality - low_power)
        tot_mips_used += max_quality + low_power
        tot_mips_in_max_quality += max_quality
        data_center_capacity = max(data_center_capacity, total_available)
    
    df = pd.DataFrame(summary)

    df['Time'] = pd.to_datetime(df['Time'], unit='s', origin=date)

    x = df['Time']

    ax.fill_between(x, df['Low Power'] + df['Max Quality'], data_center_capacity, hatch='xxx',
        alpha=0.4,
        edgecolor='black',
        color='grey',
        label='Unused')
    ax.fill_between(x, df['Low Power'], df['Low Power'] + df['Max Quality'], hatch='...',
        alpha=0.4,
        edgecolor='black',
        color='blue',
        label='Max-quality')
    ax.fill_between(x, df['Low Power'], hatch='///',
        alpha=0.4,
        edgecolor='black',
        color='red',
        label='Low-power')

    ax.xaxis.set_minor_locator(dates.HourLocator(interval=4))   # every 4 hours
    ax.xaxis.set_minor_formatter(dates.DateFormatter('%H:%M'))  # hours and minutes
    ax.xaxis.set_major_locator(dates.DayLocator(interval=1))    # every day
    ax.xaxis.set_major_formatter(dates.DateFormatter('\n%d-%m-%Y')) 

    ax.set(xlabel='Simulation Time', ylabel='Datacenter Capacity (MIPS)')
    ax.legend(loc="lower right")
    ax.set_title('(b) Datacenter performance analysis', fontsize=12)

    return tot_mips_in_max_quality / tot_mips_used
    

def analyze_power(clPower: str, date: str, fig, ax):
    df = pd.read_csv(clPower, skiprows=[1])

    # Prise vector from UK Next Saver 
    # https://www.eonnext.com/tariffs/next-smart-saver
    price_vector = [0.233, 0.233, 0.190, 0.190, 0.190, 0.233, 0.233, 0.233, 0.233, 0.233, 0.233, 0.233, 
                    0.233, 0.233, 0.233, 0.233, 0.447, 0.447, 0.447, 0.233, 0.233, 0.233, 0.233, 0.233]

    joule_to_watt_h = 3600
    
    table_line = {
        'total_energy_demand': 0.0,
        'green_energy_%' : 0.0,
        'fossil_energy_%' : 0.0,
        'storage_energy_%' : 0.0,
        'price': 0.0,
        'emission': 0.0,
        'avg_battery_charge': 0.0
    }
    
    last_time = 0
    lines = 0
    for index, row in df.iterrows():
        time_frame = row['Time'] - last_time
        last_time = row['Time']
        local_time_in_hour = (int (row['Time'] / 3600)) % len(price_vector)
        
        dc_demand = row['DC Power Demand'] * time_frame
        green_energy = row['Green Line'] * time_frame
        fossil_energy = row['Fossil Line'] * time_frame
        storage_energy = row['Storage Output Line'] * time_frame

        if dc_demand == green_energy + fossil_energy + storage_energy:
            table_line['total_energy_demand'] += dc_demand
            table_line['price'] += fossil_energy / (joule_to_watt_h * 1000) * price_vector[local_time_in_hour]
            table_line['emission'] += fossil_energy / (joule_to_watt_h * 1000000) * 342.57 + green_energy / (joule_to_watt_h * 1000000) * 14.06
            table_line['fossil_energy_%'] += fossil_energy
            table_line['green_energy_%'] += green_energy
            table_line['storage_energy_%'] += row['Storage Output Line'] * time_frame
            table_line['avg_battery_charge'] += row['AVG charge percentage']
            lines += 1
    
    table_line['fossil_energy_%'] /= table_line['total_energy_demand']
    table_line['green_energy_%'] /= table_line['total_energy_demand']
    table_line['storage_energy_%'] /= table_line['total_energy_demand']
    table_line['total_energy_demand'] /= joule_to_watt_h
    table_line['avg_battery_charge'] /= lines
        

    # Prepare for the Power grid Output plot
    df['Time'] = pd.to_datetime(df['Time'], unit='s', origin=date)
    x = df['Time']

    ax.fill_between(x, df['Green Line'] + df['Storage Output Line'], df['Green Line'] + df['Storage Output Line'] + df['Fossil Line'], hatch='xxx',
        alpha=0.4,
        edgecolor='black',
        color='black',
        label='Fossil Line')
    ax.fill_between(x, df['Green Line'], df['Green Line'] + df['Storage Output Line'], hatch='...',
        alpha=0.4,
        edgecolor='black',
        color='pink',
        label='Storage Line')
    ax.fill_between(x, df['Green Line'], hatch='///',
        alpha=0.4,
        edgecolor='black',
        color='green',
        label='Green Line')

    ax.xaxis.set_minor_locator(dates.HourLocator(interval=4))   # every 4 hours
    ax.xaxis.set_minor_formatter(dates.DateFormatter('%H:%M'))  # hours and minutes
    ax.xaxis.set_major_locator(dates.DayLocator(interval=1))    # every day
    ax.xaxis.set_major_formatter(dates.DateFormatter('\n%d-%m-%Y')) 

    ax.set( ylabel='Power Grid Output (W)')
    ax.legend(loc="lower right")
    ax.set_title('(a) Datacenter power analysis', fontsize=12)

    return table_line
    

def parse_arguments(args_line: list[str]) -> argparse.Namespace:
    '''Parse the program command line'''

    parser = argparse.ArgumentParser(description='Amethyst test suite')

    subparser = parser.add_subparsers(required=True)

    planet_lab_parser = subparser.add_parser('planet-lab', help='Command to get the paper results for the planet lab scenario')
    planet_lab_parser.set_defaults(func=run_planet_lab)
    planet_lab_parser.add_argument('-w', '--workload', dest='arg_workload', 
                        help='Specify the workload folder to run',
                        metavar='PATH')
    planet_lab_parser.add_argument('-g', '--grid-config', dest='arg_grid_conf', 
                        help='Specify the power grid json config file',
                        metavar='PATH')
    planet_lab_parser.add_argument('-d', '--date', dest='arg_date', 
                        help='Specify the date of the simulation [01-01-2017 and 31-12-2019]')
    planet_lab_parser.add_argument('-tl', '--timeLimit', dest='arg_limit', 
                        help='Specify the simulation time limit', default=(24 * 60 * 60), required=False)
    planet_lab_parser.add_argument('-o', '--outdir', dest='arg_out',
                        help='Specify the output directory', 
                        metavar='PATH', default=PWD)
    planet_lab_parser.add_argument('--all', dest='do_all', action='store_true',
                        help='Run all the integration test')
    
    guisen_parser = subparser.add_parser('guisen-ye', help='Command to get the paper results for the Guisen Ye scenario')
    guisen_parser.set_defaults(func=run_guisen_ye)
    guisen_parser.add_argument('-w', '--workload', dest='arg_workload', 
                        help='Specify the workload folder to run',
                        metavar='PATH')
    guisen_parser.add_argument('-g', '--grid-config', dest='arg_grid_conf', 
                        help='Specify the power grid json config file',
                        metavar='PATH')
    guisen_parser.add_argument('-d', '--date', dest='arg_date', 
                        help='Specify the date of the simulation [01-01-2017 and 31-12-2019]')
    guisen_parser.add_argument('-tl', '--timeLimit', dest='arg_limit', 
                        help='Specify the simulation time limit', default=(24 * 60 * 60))
    guisen_parser.add_argument('-o', '--outdir', dest='arg_out',
                        help='Specify the output directory', 
                        metavar='PATH', default=PWD, required=False)
    guisen_parser.add_argument('--all', dest='do_all', action='store_true',
                        help='Run all the integration test')
    
    analyze_parser = subparser.add_parser('analyze', help='Command to analyze a specific test')
    analyze_parser.set_defaults(func=analyze)
    analyze_parser.add_argument('-f', '--file', dest='arg_summary_file', 
                        help='Specify the summary JSON file to analyze',
                        metavar='PATH')
    analyze_parser.add_argument('--no-plot', dest='do_plot', action='store_false', 
                        help='Disable the plotting of the graph',)
    analyze_parser.add_argument('-d', '--dir', dest='arg_results', 
                        help='Specify the directory with all the results to compare',
                        metavar='PATH')
    
    
    return parser.parse_args(args_line)

def main() -> None:
    '''Entry point of the program'''

    #df = pd.read_csv('docs/datasets/weather/2018.csv', skiprows=[1])
    #df['Time'] = df['Month'] * 31 * 24 + df['Day'] * 24 + df['Hour']
    #fig = px.line(df, x = 'Time', y = ['GHI'])
    #fig.show()
    #fig = px.line(df, x = 'Time', y = ['Wind Speed'])
    #fig.show()

    options = parse_arguments(sys.argv[1:])
    try:
        options.func(options)
    except Exception as e:
        print('Unespected error: ' + str(e))

if __name__ == '__main__':
    main()
