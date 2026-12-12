import java.io.*;
public class CheckMeshFloat {
  public static void main(String[] args) throws Exception {
    long count=0;
    try (var in=new DataInputStream(new BufferedInputStream(new FileInputStream(args[0])))) {
      while(in.available()>0){
        float[][] vs=new float[3][8];for(float[] v:vs)for(int j=0;j<8;j++)v[j]=in.readFloat();
        float[] p=vs[0],q=vs[1],r=vs[2];
        double ux=q[0]-p[0],uy=q[1]-p[1],uz=q[2]-p[2];
        double vx=r[0]-p[0],vy=r[1]-p[1],vz=r[2]-p[2];
        double nx=uy*vz-uz*vy,ny=uz*vx-ux*vz,nz=ux*vy-uy*vx;
        if(nx*nx+ny*ny+nz*nz<=1e-20)throw new AssertionError("loader degenerate "+count);
        for(float[] v:vs) {
          double length=v[5]*v[5]+v[6]*v[6]+v[7]*v[7];
          if(Math.abs(length-1)>0.002||nx*v[5]+ny*v[6]+nz*v[7]<=0)throw new AssertionError("normal "+count);
        }
        float bx=(q[1]-p[1])*(r[2]-p[2])-(q[2]-p[2])*(r[1]-p[1]);
        float by=(q[2]-p[2])*(r[0]-p[0])-(q[0]-p[0])*(r[2]-p[2]);
        float bz=(q[0]-p[0])*(r[1]-p[1])-(q[1]-p[1])*(r[0]-p[0]);
        if(bx*bx+by*by+bz*bz<=1e-20F)throw new AssertionError("identity bake degenerate "+count);
        count++;
      }
    }
    System.out.println("PASS: "+count+" triangles using actual Java loader and identity-bake arithmetic");
  }
}
