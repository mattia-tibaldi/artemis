from random import randrange
import pandas as pd
import matplotlib.pyplot as plt 
import matplotlib.dates as dates
from tabulate import tabulate
from collections import OrderedDict

import argparse
import sys
import os
import json


def generate_stocastic_workload():
    for i in range(20):
        file_name = 'utilization_vm_' + str(i)
        with open(file_name, 'w') as out:
            for i in range(288 * 31):
                out.write(str(randrange(90)))
                out.write('\n')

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

    if fig == 0:
        ax.fill_between(x, df['Low Power'] + df['Max Quality'], data_center_capacity, hatch='xxx',
            alpha=0.4,
            edgecolor='black',
            color='grey')
        ax.fill_between(x, df['Low Power'], df['Low Power'] + df['Max Quality'], hatch='...',
            alpha=0.4,
            edgecolor='black',
            color='blue'
            )
        ax.fill_between(x, df['Low Power'], hatch='///',
            alpha=0.4,
            edgecolor='black',
            color='red')

        ax.xaxis.set_major_locator(dates.HourLocator(interval=4))   # every 4 hours
        ax.xaxis.set_major_formatter(dates.DateFormatter('%H:%M'))  # hours and minutes
        #ax.xaxis.set_major_locator(dates.DayLocator(interval=1))    # every day
        #ax.xaxis.set_major_formatter(dates.DateFormatter('\n%d-%m-%Y')) 
        #ax.set_title('(c) Performance analysis in winter', fontsize=10)
        ax.set(ylabel='DC Capacity (MIPS)')
    else:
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

        ax.xaxis.set_major_locator(dates.HourLocator(interval=4))   # every 4 hours
        ax.xaxis.set_major_formatter(dates.DateFormatter('%H:%M'))  # hours and minutes
        #ax.legend(bbox_to_anchor=(-0.1, 2.1, 1.0, .102), loc='upper left', ncols=2)
        #ax.xaxis.set_major_locator(dates.DayLocator(interval=1))    # every day
        #ax.xaxis.set_major_formatter(dates.DateFormatter('\n%d-%m-%Y')) 
        #ax.set_title('(d) Performance analysis in summer', fontsize=10)

    return tot_mips_in_max_quality / tot_mips_used
    

def analyze_power(clPower: str, date: str, fig, ax):
    df = pd.read_csv(clPower, skiprows=[1])

    # Prepare for the Power grid Output plot
    df['Time'] = pd.to_datetime(df['Time'], unit='s', origin=date)
    x = df['Time']

    #ax.legend(loc="upper right")
    if fig == 0:
        ax.fill_between(x, df['Green Line'] + df['Storage Output Line'], df['Green Line'] + df['Storage Output Line'] + df['Fossil Line'], hatch='xxx',
            alpha=0.4,
            edgecolor='black',
            color='black',
            label='Fossil Power')
        ax.fill_between(x, df['Green Line'], df['Green Line'] + df['Storage Output Line'], hatch='...',
            alpha=0.4,
            edgecolor='black',
            color='pink',
            label='Storage Power')
        ax.fill_between(x, df['Green Line'], hatch='///',
            alpha=0.4,
            edgecolor='black',
            color='green',
            label='Green Power')
        
        ax.get_xaxis().set_visible(False)
        ax.set_title('(a) Power and performance analysis in winter', fontsize=10)
        ax.set( ylabel='Microgrid Output (W)')
        #ax.legend(bbox_to_anchor=(-0.1, 1.1, 1.0, .102), loc='lower left', ncols=2)
    else:
        ax.fill_between(x, df['Green Line'] + df['Storage Output Line'], df['Green Line'] + df['Storage Output Line'] + df['Fossil Line'], hatch='xxx',
            alpha=0.4,
            edgecolor='black',
            color='black')
        ax.fill_between(x, df['Green Line'], df['Green Line'] + df['Storage Output Line'], hatch='...',
            alpha=0.4,
            edgecolor='black',
            color='pink')
        ax.fill_between(x, df['Green Line'], hatch='///',
            alpha=0.4,
            edgecolor='black',
            color='green')

        ax.get_xaxis().set_visible(False)
        ax.set_title('(b) Power and performance analysis in summer', fontsize=10)


def analyze_host_histories_pl(clHistories: list[str], date: str, fig, ax):
    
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

    if fig == 0:
        ax.fill_between(x, df['Low Power'] + df['Max Quality'], 250000, hatch='xxx',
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

        ax.xaxis.set_major_locator(dates.HourLocator(interval=4))   # every 4 hours
        ax.xaxis.set_major_formatter(dates.DateFormatter('%H:%M'))  # hours and minutes
        #ax.xaxis.set_major_locator(dates.DayLocator(interval=1))    # every day
        #ax.xaxis.set_major_formatter(dates.DateFormatter('\n%d-%m-%Y')) 
        #ax.set_title('(c) Performance analysis in winter', fontsize=10)
        ax.set(ylabel='DC Capacity (MIPS)')
    else:
        ax.fill_between(x, df['Low Power'] + df['Max Quality'], 250000, hatch='xxx',
            alpha=0.4,
            edgecolor='black',
            color='grey')
        ax.fill_between(x, df['Low Power'], df['Low Power'] + df['Max Quality'], hatch='...',
            alpha=0.4,
            edgecolor='black',
            color='blue')
        ax.fill_between(x, df['Low Power'], hatch='///',
            alpha=0.4,
            edgecolor='black',
            color='red')

        ax.xaxis.set_major_locator(dates.HourLocator(interval=4))   # every 4 hours
        ax.xaxis.set_major_formatter(dates.DateFormatter('%H:%M'))  # hours and minutes
        #ax.xaxis.set_major_locator(dates.DayLocator(interval=1))    # every day
        #ax.xaxis.set_major_formatter(dates.DateFormatter('\n%d-%m-%Y')) 
        #ax.set_title('(d) Performance analysis in summer', fontsize=10)

    return tot_mips_in_max_quality / tot_mips_used
    

def analyze_power_pl(clPower: str, date: str, fig, ax):
    df = pd.read_csv(clPower, skiprows=[1])

    # Prepare for the Power grid Output plot
    df['Time'] = pd.to_datetime(df['Time'], unit='s', origin=date)
    x = df['Time']

    #ax.legend(loc="upper right")
    if fig == 0:
        ax.fill_between(x, df['Green Line'] + df['Storage Output Line'], df['Green Line'] + df['Storage Output Line'] + df['Fossil Line'], hatch='xxx',
            alpha=0.4,
            edgecolor='black',
            color='black',
            label='Fossil Power')
        ax.fill_between(x, df['Green Line'], df['Green Line'] + df['Storage Output Line'], hatch='...',
            alpha=0.4,
            edgecolor='black',
            color='pink',
            label='Storage Power')
        ax.fill_between(x, df['Green Line'], hatch='///',
            alpha=0.4,
            edgecolor='black',
            color='green',
            label='Green Power')
        
        ax.get_xaxis().set_visible(False)
        ax.set_title('(a) Power and performance analysis with GF', fontsize=10)
        ax.set( ylabel='Microgrid Output (W)')
        
    else:
        ax.fill_between(x, df['Green Line'] + df['Storage Output Line'], df['Green Line'] + df['Storage Output Line'] + df['Fossil Line'], hatch='xxx',
            alpha=0.4,
            edgecolor='black',
            color='black')
        ax.fill_between(x, df['Green Line'], df['Green Line'] + df['Storage Output Line'], hatch='...',
            alpha=0.4,
            edgecolor='black',
            color='pink')
        ax.fill_between(x, df['Green Line'], hatch='///',
            alpha=0.4,
            edgecolor='black',
            color='green')

        ax.get_xaxis().set_visible(False)
        ax.set_title('(b) Power and performance analysis with GR', fontsize=10)

def main():

    files_ff = ['output/figures/summary_S4GBR5WHEE.json', 'output/figures/summary_Y50TSVDF3X.json']
    files_ca = ['output/figures/summary_6VO5ZGGD6I.json', 'output/figures/summary_87OEBOIMG8.json']

    plt.rcParams["font.family"] = "Times New Roman"
    fig, axes = plt.subplots(2, 2, layout='constrained', figsize=(6.4, 3.8))

    x = 0
    for file in files_ca:
        if os.path.isfile(file):
            with open(file, 'r') as summary:
                content = json.load(summary)
                sim_outputs = content['sim-outputs']
                sim_inputs = content['sim-inputs']

                day, month, year = sim_inputs['start_time'].split('-')
                start_date = year + '-' + month + '-' + day

                analyze_power(sim_outputs['power-file'], start_date, x, axes[0, x])
                analyze_host_histories(sim_outputs['host-history-files'], start_date, x, axes[1, x])
        x += 1
    
    #fig.tight_layout()
    handles_power, power_labels = axes[0, 0].get_legend_handles_labels()
    handles_dc, dc_labels = axes[1, 1].get_legend_handles_labels()
    fig.legend(handles_power, power_labels, loc='outside upper left', ncol=2)
    fig.legend(handles_dc, dc_labels, loc='outside upper right', ncol=2)
    plt.savefig("plot.pdf", format="pdf")  
    plt.show()

def planetlab():

    files = ['output/summary_Y3LFH8OHEI.json', 'output/summary_KW7GURUJB3.json']

    plt.rcParams["font.family"] = "Times New Roman"
    fig, axes = plt.subplots(2, 2, layout='constrained', figsize=(6.4, 3.5))

    x = 0
    for file in files:
        if os.path.isfile(file):
            with open(file, 'r') as summary:
                content = json.load(summary)
                sim_outputs = content['sim-outputs']
                sim_inputs = content['sim-inputs']

                day, month, year = sim_inputs['start_time'].split('-')
                start_date = year + '-' + month + '-' + day

                analyze_power_pl(sim_outputs['power-file'], start_date, x, axes[0, x])
                analyze_host_histories_pl(sim_outputs['host-history-files'], start_date, x, axes[1, x])
        x += 1
    
    #fig.tight_layout()
    handles_power, power_labels = axes[0, 0].get_legend_handles_labels()
    handles_dc, dc_labels = axes[1, 0].get_legend_handles_labels()
    fig.legend(handles_power, power_labels, loc='outside upper left', ncol=2)
    fig.legend(handles_dc, dc_labels, loc='outside upper right', ncol=2)
    plt.savefig("plot.pdf", format="pdf")  
    plt.show()

if __name__ == '__main__':
    #main()
    planetlab()