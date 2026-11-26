#!/usr/bin/env bash

set -xe

data_dir=../data
pushd $data_dir

exe=./../student-java/build/install/lab03/bin/lab03

qs="Q1.txt Q2.txt Q6.txt Q12.txt"
#out="report.csv"
out="splitting.csv"
echo "from,to,day,searcher,threads,threshold,time,work0,work1,work2,work3,work4,work5,work6,work7,work8,work9,work10,work11,work12,work13,work14,work15,work16,work17,work18,work19,work20,work21,work22,work23,work24,work25,work26,work27,work28,work29,work30,work31" \
  > $out

for threshold in $(echo 1 16 128 1024 2048 4096 1000000000); do
   date
   $exe "Q1.txt" report splitting 16 $threshold >> $out
done

#for q in $qs; do
#  for nThreads in $(echo 32 16 8 4 2 1); do
#     date
#     $exe $q report forking $nThreads >> $out
#     $exe $q report splitting $nThreads 128 >> $out
#  done
#   date
#   $exe $q report linear >> $out
#done

date
popd
