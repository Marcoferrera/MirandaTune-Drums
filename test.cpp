#include "engine.cpp"
#include <iostream>
#include <random>
int main(){
    const int n=4608;
    double x[n]={};
    if(detect(x,n,0)!=0) return 1;
    std::mt19937 gen(42);
    std::normal_distribution<double> noise(0,0.02);
    for(auto &v:x) v=noise(gen);
    if(detect(x,n,0)!=0) return 2;
    std::pair<double,int> samples[]={{196,0},{146.83,2},{110,3},{98,4},{65.41,1},{95,1}};
    for(auto [f,t]:samples){
        for(int i=0;i<n;i++) x[i]=0.55*sin(2*kPi*f*i/22050)*exp(-0.6*i/n)+noise(gen)*.05;
        double y=detect(x,n,t);
        std::cout<<f<<" -> "<<y<<std::endl;
        if(!(y>0) || fabs(y-f)>1) return 3;
    }
}
